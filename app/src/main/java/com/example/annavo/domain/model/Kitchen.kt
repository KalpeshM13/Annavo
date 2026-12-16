package com.example.annavo.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class KitchenItem(
    val id: String,
    val name: String,
    val quantity: Double,
    val unit: Unit,
    val category: KitchenCategory,
    val expiryDate: Long? = null,
    val location: StorageLocation = StorageLocation.PANTRY,
    val notes: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isExpiringSoon: Boolean
        get() = expiryDate?.let { it - System.currentTimeMillis() < 3 * 24 * 60 * 60 * 1000 } ?: false

    val isExpired: Boolean
        get() = expiryDate?.let { it < System.currentTimeMillis() } ?: false

    val displayQuantity: String
        get() = "${if (quantity == quantity.toInt().toDouble()) quantity.toInt() else quantity} ${unit.abbreviation}"
}

@Serializable
enum class KitchenCategory(
    val displayName: String,
    val iconName: String
) {
    PRODUCE("Produce", "leaf"),
    MEAT_SEAFOOD("Meat & Seafood", "fish"),
    DAIRY_EGGS("Dairy & Eggs", "egg"),
    PANTRY("Pantry", "package"),
    FROZEN("Frozen", "snowflake"),
    BEVERAGES("Beverages", "cup"),
    SPICES_CONDIMENTS("Spices & Condiments", "spice"),
    BAKING("Baking", "cake"),
    CANNED_JARRED("Canned & Jarred", "jar"),
    SNACKS("Snacks", "cookie"),
    OTHER("Other", "box")
}

@Serializable
enum class StorageLocation {
    PANTRY, REFRIGERATOR, FREEZER, COUNTERTOP, SPICE_RACK, WINE_RACK
}

@Serializable
enum class EquipmentCategory(val displayName: String) {
    COOKWARE("Cookware"),
    APPLIANCES("Appliances"),
    TOOLS("Tools")
}

@Serializable
data class KitchenEquipmentItem(
    val id: String,
    val name: String,
    val category: EquipmentCategory,
    val available: Boolean = true,
    val notes: String? = null,
    val isCustom: Boolean = false
)

@Serializable
data class PantryStaple(
    val id: String,
    val name: String
)

object DefaultKitchenCatalog {
    val equipment: List<KitchenEquipmentItem> = listOf(
        // Cookware
        KitchenEquipmentItem("eq_saute_pan", "Frying Pan / Tawa", EquipmentCategory.COOKWARE, available = true),
        KitchenEquipmentItem("eq_sauce_pan", "Saucepan / Pot", EquipmentCategory.COOKWARE, available = true),
        KitchenEquipmentItem("eq_kadhai", "Kadhai / Wok", EquipmentCategory.COOKWARE, available = true),
        KitchenEquipmentItem("eq_pressure_cooker", "Pressure Cooker", EquipmentCategory.COOKWARE, available = true),
        KitchenEquipmentItem("eq_dutch_oven", "Dutch Oven / Heavy Pot", EquipmentCategory.COOKWARE, available = false),
        KitchenEquipmentItem("eq_baking_sheet", "Baking Sheet / Tray", EquipmentCategory.COOKWARE, available = false),
        // Appliances
        KitchenEquipmentItem("eq_stove", "Gas / Induction Stove", EquipmentCategory.APPLIANCES, available = true),
        KitchenEquipmentItem("eq_oven", "Oven", EquipmentCategory.APPLIANCES, available = false),
        KitchenEquipmentItem("eq_microwave", "Microwave", EquipmentCategory.APPLIANCES, available = false),
        KitchenEquipmentItem("eq_blender", "Blender / Mixer Grinder", EquipmentCategory.APPLIANCES, available = true),
        KitchenEquipmentItem("eq_air_fryer", "Air Fryer", EquipmentCategory.APPLIANCES, available = false),
        KitchenEquipmentItem("eq_kettle", "Electric Kettle", EquipmentCategory.APPLIANCES, available = false),
        KitchenEquipmentItem("eq_steamer", "Steamer", EquipmentCategory.APPLIANCES, available = false),
        // Tools
        KitchenEquipmentItem("eq_knife", "Chef Knife", EquipmentCategory.TOOLS, available = true),
        KitchenEquipmentItem("eq_cutting_board", "Cutting Board", EquipmentCategory.TOOLS, available = true),
        KitchenEquipmentItem("eq_spatula", "Spatula / Ladle", EquipmentCategory.TOOLS, available = true),
        KitchenEquipmentItem("eq_whisk", "Whisk", EquipmentCategory.TOOLS, available = true),
        KitchenEquipmentItem("eq_mixing_bowl", "Mixing Bowl", EquipmentCategory.TOOLS, available = true),
        KitchenEquipmentItem("eq_measuring", "Measuring Cups & Spoons", EquipmentCategory.TOOLS, available = true),
        KitchenEquipmentItem("eq_grater", "Grater / Peeler", EquipmentCategory.TOOLS, available = true)
    )

    val staples: List<PantryStaple> = listOf(
        PantryStaple("st_salt", "Salt"),
        PantryStaple("st_pepper", "Black Pepper"),
        PantryStaple("st_oil", "Cooking Oil"),
        PantryStaple("st_turmeric", "Turmeric"),
        PantryStaple("st_cumin", "Cumin"),
        PantryStaple("st_garlic", "Garlic"),
        PantryStaple("st_onion", "Onion"),
        PantryStaple("st_flour", "Wheat Flour")
    )

    val bundledIngredients: List<String> = listOf(
        "Paneer", "Chicken Breast", "Eggs", "Tofu", "Chickpeas", "Lentils (Dal)",
        "Basmati Rice", "Pasta", "Potato", "Tomato", "Onion", "Garlic", "Ginger",
        "Spinach", "Broccoli", "Bell Pepper", "Carrot", "Peas", "Cauliflower",
        "Milk", "Yogurt (Curd)", "Butter", "Cheese", "Olive Oil", "Soy Sauce",
        "Lemon", "Coriander", "Green Chili", "Oats", "Bread", "Salmon"
    )
}

@Serializable
data class KitchenInventory(
    val items: List<KitchenItem> = emptyList(),
    val equipment: List<KitchenEquipmentItem> = DefaultKitchenCatalog.equipment,
    val staples: List<PantryStaple> = DefaultKitchenCatalog.staples,
    val lastSyncedAt: Long = 0
) {
    fun itemsByCategory(): Map<KitchenCategory, List<KitchenItem>> =
        items.groupBy { it.category }

    fun expiringItems(): List<KitchenItem> =
        items.filter { it.isExpiringSoon }.sortedBy { it.expiryDate ?: Long.MAX_VALUE }

    fun expiredItems(): List<KitchenItem> =
        items.filter { it.isExpired }

    fun lowStockItems(threshold: Double = 1.0): List<KitchenItem> =
        items.filter { it.quantity <= threshold }
}

typealias Kitchen = KitchenInventory
