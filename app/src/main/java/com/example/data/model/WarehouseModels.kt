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

enum class StartZone(
    val label: String,
    val relativeX: Float,
    val relativeY: Float,
) {
    FRONT_REGISTERS("Front Registers", 0.45f, 0.88f),
    RETURNS_DESK("Returns Desk", 0.12f, 0.88f),
    CENTER_ACTION_ALLEY("Center Action Alley", 0.50f, 0.50f),
    COOLER_CORNER("Cooler / Back Left", 0.16f, 0.15f),
    BACK_RECEIVING("Back Receiving", 0.82f, 0.16f),
}

data class GridPoint(
    val x: Int,
    val y: Int,
)
