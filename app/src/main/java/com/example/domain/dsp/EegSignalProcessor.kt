package com.example.domain.dsp

import com.example.domain.model.CsvParseResult
import com.example.domain.model.EegChannelData
import com.example.domain.model.EegWindow
import com.example.domain.model.PreprocessConfig
import com.example.domain.model.WindowFeatures
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

object EegSignalProcessor {

    fun parseCsv(content: String, fileName: String): CsvParseResult {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            return CsvParseResult.Error("The selected CSV file is empty.")
        }

        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 32) {
            return CsvParseResult.Error(
                "Insufficient EEG samples (${lines.size} rows). At least 32 rows are required for windowed analysis."
            )
        }

        val delimiter = when {
            lines.first().contains(',') -> ','
            lines.first().contains(';') -> ';'
            lines.first().contains('\t') -> '\t'
            else -> ','
        }

        val firstRowTokens = lines.first().split(delimiter).map { it.trim() }
        val hasHeader = firstRowTokens.any { token -> token.toDoubleOrNull() == null }

        val headers: List<String>
        val dataLines: List<String>
        if (hasHeader) {
            headers = firstRowTokens.mapIndexed { idx, h ->
                h.ifBlank { "Channel_${idx + 1}" }
            }
            dataLines = lines.drop(1)
        } else {
            headers = firstRowTokens.indices.map { idx ->
                if (idx == 0 && firstRowTokens.size > 1) "time_sec" else "EEG_Ch${idx + 1}"
            }
            dataLines = lines
        }

        val colCount = headers.size
        if (colCount == 0) {
            return CsvParseResult.Error("Could not detect any columns in CSV file.")
        }

        val timeColIdx = headers.indexOfFirst {
            it.contains("time", ignoreCase = true) ||
                it.equals("t", ignoreCase = true) ||
                it.contains("sec", ignoreCase = true) ||
                it.contains("timestamp", ignoreCase = true)
        }
        val labelColIdx = headers.indexOfFirst {
            it.contains("label", ignoreCase = true) ||
                it.contains("seizure", ignoreCase = true) ||
                it.contains("target", ignoreCase = true) ||
                it.contains("class", ignoreCase = true)
        }

        val signalIndices = headers.indices.filter { it != timeColIdx && it != labelColIdx }
        if (signalIndices.isEmpty()) {
            return CsvParseResult.Error(
                "No numeric EEG signal channel found. Expected at least one EEG amplitude column (e.g. C3_C4 or EEG_uV)."
            )
        }

        val parsedColumns = MutableList(colCount) { mutableListOf<Double>() }
        var malformedRows = 0

        for (line in dataLines) {
            val tokens = line.split(delimiter).map { it.trim() }
            if (tokens.size != colCount) {
                malformedRows++
                if (malformedRows > dataLines.size * 0.15) {
                    return CsvParseResult.Error(
                        "Corrupted CSV structure: too many rows with mismatched column counts (expected $colCount columns)."
                    )
                }
                continue
            }
            val parsedRow = tokens.map { it.toDoubleOrNull() }
            if (parsedRow.any { it == null || it.isNaN() || it.isInfinite() }) {
                malformedRows++
                if (malformedRows > dataLines.size * 0.15) {
                    return CsvParseResult.Error(
                        "Unsupported or corrupted numeric values detected in CSV rows."
                    )
                }
                continue
            }
            parsedRow.forEachIndexed { idx, value ->
                parsedColumns[idx].add(value!!)
            }
        }

        val sampleCount = parsedColumns[signalIndices.first()].size
        if (sampleCount < 32) {
            return CsvParseResult.Error(
                "Too few valid numeric EEG rows ($sampleCount). Need at least 32 valid samples."
            )
        }

        val warnings = mutableListOf<String>()
        if (malformedRows > 0) {
            warnings.add("Skipped $malformedRows malformed or non-numeric row(s).")
        }

        val timestamps: List<Double>
        val estimatedFs: Double
        if (timeColIdx >= 0) {
            val rawTime = parsedColumns[timeColIdx]
            val t0 = rawTime.first()
            timestamps = rawTime.map { it - t0 }
            val dtList = timestamps.zipWithNext { a, b -> b - a }.filter { it > 0.0 }
            val avgDt = if (dtList.isNotEmpty()) dtList.average() else 1.0 / 64.0
            estimatedFs = (1.0 / avgDt).coerceIn(16.0, 512.0)
        } else {
            estimatedFs = 64.0
            timestamps = List(sampleCount) { idx -> idx / estimatedFs }
            warnings.add("No explicit time column detected; assumed 64 Hz sampling rate.")
        }

        val channelMap = linkedMapOf<String, List<Double>>()
        signalIndices.forEach { idx ->
            channelMap[headers[idx]] = parsedColumns[idx]
        }

        val groundTruth = if (labelColIdx >= 0) {
            parsedColumns[labelColIdx].map { if (it >= 0.5) 1 else 0 }
        } else {
            null
        }

        return CsvParseResult.Success(
            fileName = fileName,
            availableChannels = channelMap.keys.toList(),
            timestampsSec = timestamps,
            channelMap = channelMap,
            groundTruthLabels = groundTruth,
            estimatedSamplingRateHz = estimatedFs,
            warnings = warnings
        )
    }

    fun preprocessChannel(
        sourceName: String,
        channelName: String,
        timestampsSec: List<Double>,
        rawSignal: List<Double>,
        groundTruthLabels: List<Int>?,
        config: PreprocessConfig
    ): EegChannelData {
        val baselineCorrected = if (config.removeBaseline) {
            removeBaseline(rawSignal)
        } else {
            rawSignal
        }

        val filtered = bandpassAndNotchFilter(
            signal = baselineCorrected,
            fs = config.samplingRateHz,
            lowCutHz = config.lowCutHz,
            highCutHz = config.highCutHz
        )

        val normalized = if (config.normalizeZScore) {
            zScoreNormalize(filtered)
        } else {
            filtered
        }

        return EegChannelData(
            sourceName = sourceName,
            channelName = channelName,
            samplingRateHz = config.samplingRateHz,
            timestampsSec = timestampsSec,
            rawMicroVolts = rawSignal,
            filteredMicroVolts = filtered,
            normalizedValues = normalized,
            groundTruthLabels = groundTruthLabels
        )
    }

    fun removeBaseline(signal: List<Double>): List<Double> {
        if (signal.isEmpty()) return emptyList()
        val mean = signal.average()
        return signal.map { it - mean }
    }

    /**
     * Lightweight single-channel neonatal EEG preprocessing:
     * 1st-order RC high-pass filter (removes slow DC drift < lowCutHz) +
     * exponential low-pass smoothing (suppresses > highCutHz EMG noise).
     */
    fun bandpassAndNotchFilter(
        signal: List<Double>,
        fs: Double,
        lowCutHz: Double,
        highCutHz: Double
    ): List<Double> {
        if (signal.size < 4 || fs <= 0.0) return signal

        val dt = 1.0 / fs
        // High-pass filter
        val rcHigh = 1.0 / (2.0 * PI * max(0.1, lowCutHz))
        val alphaHigh = rcHigh / (rcHigh + dt)
        val highPassed = MutableList(signal.size) { 0.0 }
        highPassed[0] = 0.0
        for (i in 1 until signal.size) {
            highPassed[i] = alphaHigh * (highPassed[i - 1] + signal[i] - signal[i - 1])
        }

        // Low-pass filter
        val effectiveHigh = min(highCutHz, fs * 0.45)
        val rcLow = 1.0 / (2.0 * PI * max(1.0, effectiveHigh))
        val alphaLow = dt / (rcLow + dt)
        val lowPassed = MutableList(signal.size) { 0.0 }
        lowPassed[0] = highPassed[0]
        for (i in 1 until signal.size) {
            lowPassed[i] = lowPassed[i - 1] + alphaLow * (highPassed[i] - lowPassed[i - 1])
        }

        return lowPassed
    }

    fun zScoreNormalize(signal: List<Double>): List<Double> {
        if (signal.isEmpty()) return emptyList()
        val mean = signal.average()
        val variance = signal.sumOf { (it - mean) * (it - mean) } / signal.size
        val std = sqrt(variance).coerceAtLeast(1e-6)
        return signal.map { ((it - mean) / std).coerceIn(-6.0, 6.0) }
    }

    fun extractWindowFeatures(
        filteredSlice: List<Double>,
        fs: Double
    ): WindowFeatures {
        if (filteredSlice.isEmpty()) {
            return WindowFeatures(0.0, 0.0, 0.0, 0.0, 0.0)
        }
        val n = filteredSlice.size
        val rms = sqrt(filteredSlice.sumOf { it * it } / n)

        var lineLength = 0.0
        var zeroCrossings = 0
        for (i in 1 until n) {
            lineLength += abs(filteredSlice[i] - filteredSlice[i - 1])
            if ((filteredSlice[i - 1] >= 0 && filteredSlice[i] < 0) ||
                (filteredSlice[i - 1] < 0 && filteredSlice[i] >= 0)
            ) {
                zeroCrossings++
            }
        }
        val normLineLength = lineLength / max(1, n - 1)
        val durationSec = n / max(1.0, fs)
        val zcr = zeroCrossings / max(0.01, durationSec)

        // Coarse DFT over neonatal band (0.5 Hz to 14 Hz) for dominant frequency & ictal ratio (1-5 Hz)
        var maxPower = -1.0
        var dominantFreq = 1.0
        var ictalPower = 0.0
        var totalPower = 1e-9

        var freq = 0.5
        while (freq <= min(14.0, fs * 0.45)) {
            var real = 0.0
            var imag = 0.0
            val omega = 2.0 * PI * freq / fs
            for (i in 0 until n) {
                val sample = filteredSlice[i]
                real += sample * cos(omega * i)
                imag -= sample * sin(omega * i)
            }
            val power = real * real + imag * imag
            totalPower += power
            if (freq in 1.2..5.5) {
                ictalPower += power
            }
            if (power > maxPower) {
                maxPower = power
                dominantFreq = freq
            }
            freq += 0.5
        }

        return WindowFeatures(
            rmsAmplitudeUv = rms,
            lineLength = normLineLength,
            dominantFreqHz = dominantFreq,
            zeroCrossingRate = zcr,
            ictalBandRatio = (ictalPower / totalPower).coerceIn(0.0, 1.0)
        )
    }

    fun segmentWindows(
        channelData: EegChannelData,
        config: PreprocessConfig
    ): List<Pair<IntRange, WindowFeatures>> {
        val totalSamples = channelData.normalizedValues.size
        val fs = channelData.samplingRateHz.coerceAtLeast(16.0)
        val windowSamples = (config.windowSizeSec * fs).toInt().coerceAtLeast(32).coerceAtMost(totalSamples)
        val stepSamples = (windowSamples * (1f - config.overlapRatio)).toInt().coerceAtLeast(16)

        val segments = mutableListOf<Pair<IntRange, WindowFeatures>>()
        var start = 0
        while (start + windowSamples <= totalSamples) {
            val end = start + windowSamples
            val slice = channelData.filteredMicroVolts.subList(start, end)
            val features = extractWindowFeatures(slice, fs)
            segments.add((start until end) to features)
            start += stepSamples
        }
        return segments
    }
}
