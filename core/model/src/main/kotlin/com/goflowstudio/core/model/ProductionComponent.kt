package com.goflowstudio.core.model

/** The parts of the production system shown on the Home screen. */
enum class ProductionComponent(val title: String) {
    AiDirector("AI Director"),
    FlowBrowser("Flow Browser"),
    FlowExtension("Flow Extension"),
    ElevenLabs("ElevenLabs"),
    EditingBrain("Editing Brain"),
    CloudRendering("Cloud Rendering"),
}

/**
 * The status of one [ProductionComponent].
 *
 * @property detail One short sentence saying what was checked or why the state is what it is.
 * @property availableInPhase The development phase that adds the missing capability, if any.
 */
data class ComponentStatus(
    val component: ProductionComponent,
    val kind: StatusKind,
    val detail: String,
    val availableInPhase: Int? = null,
)
