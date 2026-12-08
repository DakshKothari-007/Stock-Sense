package com.simats.stocksense.feature.inventory.icon

/**
 * Shared priority icon rules synced with config/product_icon_rules.json
 * and app/src/main/assets/product_icon_rules.json.
 */
object ProductIconRules {

    data class PriorityRule(val phrase: String, val iconKey: String)

    data class PriorityGroup(
        val name: String,
        val isFoodBeverage: Boolean,
        val rules: List<PriorityRule>
    )

    val PRIORITY_GROUPS: List<PriorityGroup> = listOf(
        PriorityGroup(
            name = "household_cleaning",
            isFoodBeverage = false,
            rules = listOf(
                PriorityRule("glass cleaner", "lotion_bottle"),
                PriorityRule("toilet cleaner", "lotion_bottle"),
                PriorityRule("floor cleaner", "lotion_bottle"),
                PriorityRule("bathroom cleaner", "lotion_bottle"),
                PriorityRule("kitchen cleaner", "lotion_bottle"),
                PriorityRule("surface cleaner", "lotion_bottle"),
                PriorityRule("dishwash liquid", "lotion_bottle"),
                PriorityRule("dishwash gel", "lotion_bottle"),
                PriorityRule("dish wash", "lotion_bottle"),
                PriorityRule("liquid detergent", "lotion_bottle"),
                PriorityRule("detergent liquid", "lotion_bottle"),
                PriorityRule("detergent powder", "soap_bar"),
                PriorityRule("washing powder", "soap_bar"),
                PriorityRule("surf excel", "soap_bar"),
                PriorityRule("easy wash", "soap_bar"),
                PriorityRule("dishwash bar", "soap_bar"),
                PriorityRule("vim bar", "soap_bar"),
                PriorityRule("scrub sponge", "sponge"),
                PriorityRule("scotch brite", "sponge"),
                PriorityRule("toilet paper", "toilet_paper"),
                PriorityRule("tissue roll", "toilet_paper"),
                PriorityRule("dishwash", "lotion_bottle"),
                PriorityRule("harpic", "lotion_bottle"),
                PriorityRule("lizol", "lotion_bottle"),
                PriorityRule("colin", "lotion_bottle"),
                PriorityRule("pril", "lotion_bottle"),
                PriorityRule("phenyl", "lotion_bottle"),
                PriorityRule("cleaner", "lotion_bottle"),
                PriorityRule("spray", "lotion_bottle"),
                PriorityRule("vim", "lotion_bottle"),
                PriorityRule("ariel", "lotion_bottle"),
                PriorityRule("surf", "soap_bar"),
                PriorityRule("tide", "soap_bar"),
                PriorityRule("rin", "soap_bar"),
                PriorityRule("detergent", "soap_bar"),
                PriorityRule("sponge", "sponge"),
                PriorityRule("broom", "broom"),
                PriorityRule("bucket", "bucket")
            ).sortedByDescending { it.phrase.length }
        ),
        PriorityGroup(
            name = "personal_care",
            isFoodBeverage = false,
            rules = listOf(
                PriorityRule("dettol antiseptic", "bath_soap"),
                PriorityRule("dettol soap", "bath_soap"),
                PriorityRule("dettol handwash", "lotion_bottle"),
                PriorityRule("dental cream", "toothbrush"),
                PriorityRule("face cream", "lotion_bottle"),
                PriorityRule("skin cream", "lotion_bottle"),
                PriorityRule("cold cream", "lotion_bottle"),
                PriorityRule("body wash", "lotion_bottle"),
                PriorityRule("hand wash", "lotion_bottle"),
                PriorityRule("nail polish", "nail_polish"),
                PriorityRule("tooth paste", "toothbrush"),
                PriorityRule("tooth brush", "toothbrush"),
                PriorityRule("oral b", "toothbrush"),
                PriorityRule("close up", "toothbrush"),
                PriorityRule("toothpaste", "toothbrush"),
                PriorityRule("toothbrush", "toothbrush"),
                PriorityRule("colgate", "toothbrush"),
                PriorityRule("pepsodent", "toothbrush"),
                PriorityRule("sensodyne", "toothbrush"),
                PriorityRule("handwash", "lotion_bottle"),
                PriorityRule("shampoo", "lotion_bottle"),
                PriorityRule("conditioner", "lotion_bottle"),
                PriorityRule("moisturizer", "lotion_bottle"),
                PriorityRule("sunscreen", "lotion_bottle"),
                PriorityRule("lotion", "lotion_bottle"),
                PriorityRule("dettol", "bath_soap"),
                PriorityRule("lifebuoy", "bath_soap"),
                PriorityRule("lux", "bath_soap"),
                PriorityRule("pears", "bath_soap"),
                PriorityRule("cinthol", "bath_soap"),
                PriorityRule("santoor", "bath_soap"),
                PriorityRule("fiama", "bath_soap"),
                PriorityRule("soap", "soap_bar"),
                PriorityRule("razor", "razor"),
                PriorityRule("shaving", "razor"),
                PriorityRule("lipstick", "lipstick")
            ).sortedByDescending { it.phrase.length }
        ),
        PriorityGroup(
            name = "dairy_and_beverages",
            isFoodBeverage = true,
            rules = listOf(
                PriorityRule("pure ghee", "jar"),
                PriorityRule("desi ghee", "jar"),
                PriorityRule("cow ghee", "jar"),
                PriorityRule("ghee", "jar"),
                PriorityRule("mixed pickle", "jar"),
                PriorityRule("mango pickle", "jar"),
                PriorityRule("pickle", "jar"),
                PriorityRule("achar", "jar"),
                PriorityRule("achaar", "jar"),
                PriorityRule("mixed fruit jam", "jar"),
                PriorityRule("fruit jam", "jar"),
                PriorityRule("jam", "jar"),
                PriorityRule("murabba", "jar"),
                PriorityRule("अचार", "jar"),
                PriorityRule("ice cream", "ice_cream"),
                PriorityRule("fresh cream", "butter"),
                PriorityRule("cooking cream", "butter"),
                PriorityRule("whipping cream", "butter"),
                PriorityRule("cream", "butter"),
                PriorityRule("butter", "butter"),
                PriorityRule("makhan", "butter"),
                PriorityRule("paneer", "paneer_pack"),
                PriorityRule("cheese slices", "cheese"),
                PriorityRule("cheese", "cheese"),
                PriorityRule("curd", "fondue"),
                PriorityRule("dahi", "fondue"),
                PriorityRule("yogurt", "fondue"),
                PriorityRule("yoghurt", "fondue"),
                PriorityRule("thayir", "fondue"),
                PriorityRule("buttermilk", "cup_with_straw"),
                PriorityRule("lassi", "cup_with_straw"),
                PriorityRule("chaas", "cup_with_straw"),
                PriorityRule("sunflower oil", "canned_food"),
                PriorityRule("mustard oil", "canned_food"),
                PriorityRule("coconut oil", "canned_food"),
                PriorityRule("groundnut oil", "canned_food"),
                PriorityRule("sesame oil", "canned_food"),
                PriorityRule("gingelly oil", "canned_food"),
                PriorityRule("refined oil", "canned_food"),
                PriorityRule("cooking oil", "canned_food"),
                PriorityRule("vegetable oil", "canned_food"),
                PriorityRule("olive oil", "canned_food"),
                PriorityRule("fortune oil", "canned_food"),
                PriorityRule("saffola", "canned_food"),
                PriorityRule("nallennai", "canned_food"),
                PriorityRule("सरसों का तेल", "canned_food"),
                PriorityRule("நல்லெண்ணெய்", "canned_food"),
                PriorityRule("orange juice", "cup_with_straw"),
                PriorityRule("apple juice", "cup_with_straw"),
                PriorityRule("mango juice", "cup_with_straw"),
                PriorityRule("fruit juice", "cup_with_straw"),
                PriorityRule("tropicana", "cup_with_straw"),
                PriorityRule("real juice", "cup_with_straw"),
                PriorityRule("frooti", "cup_with_straw"),
                PriorityRule("maaza", "cup_with_straw"),
                PriorityRule("mineral water", "water_drop"),
                PriorityRule("drinking water", "water_drop"),
                PriorityRule("packaged water", "water_drop"),
                PriorityRule("water bottle", "water_drop"),
                PriorityRule("bisleri", "water_drop"),
                PriorityRule("aquafina", "water_drop"),
                PriorityRule("kinley", "water_drop"),
                PriorityRule("green tea", "green_tea"),
                PriorityRule("gold milk", "milk_bottle"),
                PriorityRule("toned milk", "milk_bottle"),
                PriorityRule("full cream milk", "milk_bottle"),
                PriorityRule("cow milk", "milk_bottle"),
                PriorityRule("amul milk", "milk_bottle"),
                PriorityRule("milk", "milk_bottle"),
                PriorityRule("doodh", "milk_bottle"),
                PriorityRule("dudh", "milk_bottle"),
                PriorityRule("paal", "milk_bottle"),
                PriorityRule("दूध", "milk_bottle"),
                PriorityRule("பால்", "milk_bottle"),
                PriorityRule("eggs", "egg"),
                PriorityRule("egg", "egg"),
                PriorityRule("water", "water_drop")
            ).sortedByDescending { it.phrase.length }
        )
    )

    val BLOCKED_AMBIGUOUS_TOKENS = setOf("glass", "bar", "drop", "oil", "nandini", "amul", "aavin", "mother")

    val MILK_REQUIRED_WORDS = setOf("milk", "doodh", "dudh", "paal", "दूध", "பால்")

    val FOOD_DEPARTMENTS = setOf(
        ProductDepartment.FRUITS,
        ProductDepartment.VEGETABLES,
        ProductDepartment.DAIRY,
        ProductDepartment.BAKERY,
        ProductDepartment.SNACKS,
        ProductDepartment.SWEETS,
        ProductDepartment.STAPLES,
        ProductDepartment.SPICES_OILS,
        ProductDepartment.BEVERAGES,
        ProductDepartment.MEAT_FISH
    )

    fun neutralIconKeyFor(dept: ProductDepartment?): String? = when (dept) {
        ProductDepartment.CLEANING -> "lotion_bottle"
        ProductDepartment.PERSONAL_CARE -> "bath_soap"
        else -> null
    }
}
