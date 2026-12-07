package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
data class FloorDepartmentDefinition(
    val id: String,
    val displayName: String,
    val shortCode: String,
    val defaultAisleHint: String = "",
    val isPerishableDefault: Boolean = false,
)

@Serializable
enum class ElementOrientation(val displayName: String) {
    AUTO("Auto (By Shape)"),
    VERTICAL("Vertical (Top/Bottom Endcaps)"),
    HORIZONTAL("Horizontal (Left/Right Endcaps)"),
}

enum class PositionType(val displayName: String) {
    AISLE_SHELF("Aisle Shelf"),
    FRONT_ENDCAP("Front Endcap"),
    BACK_ENDCAP("Back Endcap"),
    LEFT_ENDCAP("Left Endcap"),
    RIGHT_ENDCAP("Right Endcap"),
    CENTER_ACTION_ALLEY("Action Alley"),
    WALK_IN_COOLER("Walk-In Cooler"),
    FREEZER_CASE("Freezer Case"),
    FRONT_END_FENCE("Front-End Fence"),
    PERIMETER_WALL("Perimeter Wall"),
}

@Serializable
data class FloorStartLocation(
    val id: String,
    val label: String,
    val x: Int,
    val y: Int,
    val linkedZoneId: String? = null,
    val linkedDepartmentId: String? = null,
)

data class GridPoint(
    val x: Int,
    val y: Int,
)
