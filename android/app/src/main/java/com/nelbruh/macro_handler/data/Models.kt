package com.nelbruh.macro_handler.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MacroArg(
    val name: String,
    val type: String,
)

@Serializable
data class MacroInfo(
    val id: String,
    val name: String,
    val folder: String,
    val args: List<MacroArg> = emptyList(),
    val description: String? = null,
)

@Serializable
data class RunRequest(
    @SerialName("macro_id") val macroId: String,
    val args: Map<String, String> = emptyMap(),
)

@Serializable
data class RunResult(
    @SerialName("run_id") val runId: String,
)

@Serializable
data class Run(
    @SerialName("run_id") val runId: String,
    @SerialName("macro_id") val macroId: String,
    val status: String,
    val returncode: Int? = null,
    val output: String = "",
    @SerialName("started_at") val startedAt: String,
    @SerialName("finished_at") val finishedAt: String? = null,
)