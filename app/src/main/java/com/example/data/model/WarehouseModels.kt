package com.example.data.model

enum class Department(
    val displayName: String,
    val shortCode: String,
    val defaultAisleHint: String,
) {
    PRODUCE_COOLER("Walk-In Produce & Dairy", "COOL", "Cooler 1-2"),
    FREEZER("Frozen Foods", "FRZ", "Freezer 1-3"),
    BAKERY_DELI("Bakery, Meat & Deli", "DELI", "Back Wall"),
    BEVERAGES("Beverages & Water", "BEV", "Aisle 5-6"),
    DRY_GROCERY("Dry Grocery & Canned", "GROC", "Aisle 4-5"),
    SNACKS_CANDY("Snacks, Coffee & Candy", "SNCK", "Aisle 3-4"),
    HEALTH_BEAUTY("Health, Beauty & Pharmacy", "HBC", "Aisle 2-3"),
    APPAREL_HOME("Apparel & Home Goods", "HOME", "Aisle 1-2"),
    PAPER_CLEANING("Paper & Cleaning", "PAPR", "Aisle 13-14"),
    HARDLINES_AUTO("Hardware, Auto & Tools", "AUTO", "Aisle 15-16"),
    ELECTRONICS("Electronics & Office", "ELEC", "East Wall / A12"),
    SEASONAL_PATIO("Seasonal & Action Alley", "SEAS", "Center Alley / East"),
}

enum class PositionType(val displayName: String) {
    AISLE_SHELF("Aisle Shelf"),
    FRONT_ENDCAP("Front Endcap"),
    BACK_ENDCAP("Back Endcap"),
    CENTER_ACTION_ALLEY("Action Alley"),
    WALK_IN_COOLER("Walk-In Cooler"),
    FREEZER_CASE("Freezer Case"),
    FRONT_END_FENCE("Front-End Fence"),
    PERIMETER_WALL("Perimeter Wall"),
}

enum class StartZone(
    val label: String,
    val gridX: Int,
    val gridY: Int,
) {
    FRONT_REGISTERS("Front Registers", 11, 28),
    RETURNS_DESK("Returns Desk", 2, 28),
    CENTER_ACTION_ALLEY("Center Action Alley", 12, 16),
    COOLER_CORNER("Cooler / Back Left", 4, 4),
    BACK_RECEIVING("Back Receiving", 21, 5),
}

data class GridPoint(
    val x: Int,
    val y: Int,
)
