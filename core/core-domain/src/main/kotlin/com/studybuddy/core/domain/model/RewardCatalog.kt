package com.studybuddy.core.domain.model

object RewardCatalog {

    // ── Characters (bodies) ────────────────────────────────────────────────────
    // emoji field is kept as a text fallback; actual rendering uses drawable art
    // (vector XMLs or generated PNGs) via AvatarCharacterDrawables.
    val characters = listOf(
        // Free starter characters
        CharacterBody("bunny", "Bunny", "\uD83D\uDC30"),
        CharacterBody("squirrel", "Squirrel", "\uD83D\uDC3F\uFE0F"),
        CharacterBody("dog", "Dog", "\uD83D\uDC36"),
        // Purchasable characters
        CharacterBody("fox", "Fox", "\uD83E\uDD8A"),
        CharacterBody("cat", "Cat", "\uD83D\uDC31"),
        CharacterBody("unicorn", "Unicorn", "\uD83E\uDD84"),
        CharacterBody("panda", "Panda", "\uD83D\uDC3C"),
        CharacterBody("butterfly", "Butterfly", "\uD83E\uDD8B"),
        CharacterBody("owl", "Owl", "\uD83E\uDD89"),
        CharacterBody("dragon", "Dragon", "\uD83D\uDC09"),
        CharacterBody("bear", "Bear", "\uD83D\uDC3B"),
        CharacterBody("blue_monster", "Blue Monster", "\uD83D\uDC7E"),
        CharacterBody("shrimp", "Shrimp", "\uD83E\uDDE4"),
        CharacterBody("shark", "Shark", "\uD83E\uDD88"),
        CharacterBody("octopus", "Octopus", "\uD83D\uDC19"),
        CharacterBody("moose", "Moose", "\uD83E\uDEAB"),
        CharacterBody("canada_goose", "Canada Goose", "\uD83E\uDD9A"),
        CharacterBody("turkey", "Turkey", "\uD83E\uDD83"),
        // Verb Quest characters
        CharacterBody("frog", "Frog", "\uD83D\uDC38"),
        CharacterBody("snail", "Snail", "\uD83D\uDC0C"),
        CharacterBody("ladybug", "Ladybug", "\uD83D\uDC1E"),
        CharacterBody("lion", "Lion", "\uD83E\uDD81"),
        // Generated hero roster
        CharacterBody("hockey_duck", "Hockey Duck", "\uD83C\uDFD2"),
        CharacterBody("business_demon", "Business Demon", "\uD83D\uDE08"),
        CharacterBody("hero_gecko", "Hero Gecko", "\uD83E\uDD8E"),
        CharacterBody("atomic_tardigrade", "Atomic Tardigrade", "\uD83E\uDDA0"),
        CharacterBody("gadget_octopus", "Gadget Octopus", "\uD83D\uDC19"),
        CharacterBody("arcade_goose", "Arcade Goose", "\uD83D\uDD79\uFE0F"),
        // Epic characters
        CharacterBody("cyberpunk_bunny", "Cyberpunk Bunny", "\uD83D\uDC30"),
        CharacterBody("engineer_cat", "Engineer Cat", "\uD83D\uDC31"),
        CharacterBody("samurai_fox", "Samurai Fox", "\uD83E\uDD8A"),
        CharacterBody("pirate_panda", "Pirate Panda", "\uD83D\uDC3C"),
        CharacterBody("ninja_squirrel", "Ninja Squirrel", "\uD83D\uDC3F\uFE0F"),
        CharacterBody("dj_hedgehog", "DJ Hedgehog", "\uD83E\uDD94"),
        // Legendary characters
        CharacterBody("elder_dragon", "Elder Dragon", "\uD83D\uDC09"),
        CharacterBody("wizard_owl", "Wizard Owl", "\uD83E\uDD89"),
        CharacterBody("royal_unicorn", "Royal Unicorn", "\uD83E\uDD84"),
        CharacterBody("robot_dog", "Robot Dog", "\uD83E\uDD16"),
        CharacterBody("phoenix_butterfly", "Phoenix Butterfly", "\uD83E\uDD8B"),
        CharacterBody("steampunk_hamster", "Steampunk Hamster", "\uD83D\uDC39"),
        CharacterBody("space_penguin", "Space Penguin", "\uD83D\uDC27"),
        // New expanded roster (batch 3) \u2014 common tier
        CharacterBody("raccoon", "Raccoon", "\uD83E\uDD9D"),
        CharacterBody("koala", "Koala", "\uD83D\uDC28"),
        CharacterBody("otter", "Otter", "\uD83E\uDDA6"),
        CharacterBody("sloth", "Sloth", "\uD83E\uDDA5"),
        CharacterBody("hedgehog", "Hedgehog", "\uD83E\uDD94"),
        CharacterBody("flamingo", "Flamingo", "\uD83E\uDDA9"),
        // Rare tier
        CharacterBody("red_panda", "Red Panda", "\uD83D\uDC3C"),
        CharacterBody("narwhal", "Narwhal", "\uD83D\uDC0B"),
        CharacterBody("axolotl", "Axolotl", "\uD83E\uDD8E"),
        CharacterBody("peacock", "Peacock", "\uD83E\uDD9A"),
        CharacterBody("arctic_fox", "Arctic Fox", "\uD83E\uDD8A"),
        CharacterBody("dolphin", "Dolphin", "\uD83D\uDC2C"),
        // Epic tier \u2014 costume skins
        CharacterBody("astronaut_koala", "Astronaut Koala", "\uD83D\uDC28"),
        CharacterBody("chef_raccoon", "Chef Raccoon", "\uD83E\uDD9D"),
        CharacterBody("explorer_sloth", "Explorer Sloth", "\uD83E\uDDA5"),
        CharacterBody("knight_hedgehog", "Knight Hedgehog", "\uD83E\uDD94"),
        CharacterBody("pilot_narwhal", "Pilot Narwhal", "\uD83D\uDC0B"),
        CharacterBody("artist_flamingo", "Artist Flamingo", "\uD83E\uDDA9"),
        CharacterBody("scientist_axolotl", "Scientist Axolotl", "\uD83E\uDD8E"),
        // Legendary tier \u2014 new mythic creatures
        CharacterBody("crystal_stag", "Crystal Stag", "\uD83E\uDD8C"),
        CharacterBody("thunder_ram", "Thunder Ram", "\uD83D\uDC0F"),
        CharacterBody("moon_wolf", "Moon Wolf", "\uD83D\uDC3A"),
        CharacterBody("golden_griffin", "Golden Griffin", "\uD83E\uDD85"),
        CharacterBody("abyss_kraken", "Abyss Kraken", "\uD83D\uDC19"),
        CharacterBody("mythic_pegasus", "Mythic Pegasus", "\uD83E\uDD84"),
        // Curated Star Squad roster (ages 8-9)
        CharacterBody("tide_otter", "Tide Otter", "\uD83E\uDDA6"),
        CharacterBody("scholar_owl", "Scholar Owl", "\uD83E\uDD89"),
        CharacterBody("snow_leopard", "Snow Leopard", "\uD83D\uDC06"),
        CharacterBody("skater_fox", "Skater Fox", "\uD83E\uDD8A"),
        CharacterBody("cosmic_cat", "Cosmic Cat", "\uD83D\uDC31"),
        CharacterBody("crystal_dragon", "Crystal Dragon", "\uD83D\uDC09"),
    )

    // ── Character purchase items ────────────────────────────────────────────────
    // Maps each character to a RewardItem with a star cost and tier.
    // bunny, squirrel, dog are free starters; others cost stars to unlock.
    //
    // Tier pricing guide:
    //   STARTER  (0-25):   free starters
    //   COMMON   (30-75):  basic animals
    //   RARE     (100-200): popular/appealing animals
    //   EPIC     (300-500): fantasy creatures
    //   LEGENDARY(750-1500): premium/special characters
    val characterItems = listOf(
        // Starter (free)
        RewardItem("char_bunny", RewardCategory.CHARACTER, "Bunny", "\uD83D\uDC30", 0, AvatarTier.STARTER),
        RewardItem("char_squirrel", RewardCategory.CHARACTER, "Squirrel", "\uD83D\uDC3F\uFE0F", 0, AvatarTier.STARTER),
        RewardItem("char_dog", RewardCategory.CHARACTER, "Dog", "\uD83D\uDC36", 0, AvatarTier.STARTER),
        // Common
        RewardItem("char_cat", RewardCategory.CHARACTER, "Cat", "\uD83D\uDC31", 40, AvatarTier.COMMON),
        RewardItem("char_snail", RewardCategory.CHARACTER, "Snail", "\uD83D\uDC0C", 45, AvatarTier.COMMON),
        RewardItem("char_frog", RewardCategory.CHARACTER, "Frog", "\uD83D\uDC38", 55, AvatarTier.COMMON),
        RewardItem("char_shrimp", RewardCategory.CHARACTER, "Shrimp", "\uD83E\uDDE4", 45, AvatarTier.COMMON),
        RewardItem("char_turkey", RewardCategory.CHARACTER, "Turkey", "\uD83E\uDD83", 50, AvatarTier.COMMON),
        RewardItem("char_owl", RewardCategory.CHARACTER, "Owl", "\uD83E\uDD89", 60, AvatarTier.COMMON),
        RewardItem("char_fox", RewardCategory.CHARACTER, "Fox", "\uD83E\uDD8A", 65, AvatarTier.COMMON),
        // Rare
        RewardItem("char_bear", RewardCategory.CHARACTER, "Bear", "\uD83D\uDC3B", 100, AvatarTier.RARE),
        RewardItem("char_ladybug", RewardCategory.CHARACTER, "Ladybug", "\uD83D\uDC1E", 110, AvatarTier.RARE),
        RewardItem("char_butterfly", RewardCategory.CHARACTER, "Butterfly", "\uD83E\uDD8B", 120, AvatarTier.RARE),
        RewardItem("char_panda", RewardCategory.CHARACTER, "Panda", "\uD83D\uDC3C", 140, AvatarTier.RARE),
        RewardItem("char_canada_goose", RewardCategory.CHARACTER, "Canada Goose", "\uD83E\uDD9A", 150, AvatarTier.RARE),
        RewardItem("char_shark", RewardCategory.CHARACTER, "Shark", "\uD83E\uDD88", 175, AvatarTier.RARE),
        RewardItem("char_moose", RewardCategory.CHARACTER, "Moose", "\uD83E\uDEAB", 200, AvatarTier.RARE),
        // Epic
        RewardItem("char_octopus", RewardCategory.CHARACTER, "Octopus", "\uD83D\uDC19", 300, AvatarTier.EPIC),
        RewardItem("char_blue_monster", RewardCategory.CHARACTER, "Blue Monster", "\uD83D\uDC7E", 350, AvatarTier.EPIC),
        RewardItem("char_unicorn", RewardCategory.CHARACTER, "Unicorn", "\uD83E\uDD84", 400, AvatarTier.EPIC),
        RewardItem("char_lion", RewardCategory.CHARACTER, "Lion", "\uD83E\uDD81", 450, AvatarTier.EPIC),
        RewardItem(
            "char_hockey_duck",
            RewardCategory.CHARACTER,
            "Hockey Duck",
            "\uD83C\uDFD2",
            350,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_business_demon",
            RewardCategory.CHARACTER,
            "Business Demon",
            "\uD83D\uDE08",
            400,
            AvatarTier.EPIC,
        ),
        // Legendary
        RewardItem("char_dragon", RewardCategory.CHARACTER, "Dragon", "\uD83D\uDC09", 750, AvatarTier.LEGENDARY),
        RewardItem(
            "char_hero_gecko",
            RewardCategory.CHARACTER,
            "Hero Gecko",
            "\uD83E\uDD8E",
            800,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_atomic_tardigrade",
            RewardCategory.CHARACTER,
            "Atomic Tardigrade",
            "\uD83E\uDDA0",
            950,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_gadget_octopus",
            RewardCategory.CHARACTER,
            "Gadget Octopus",
            "\uD83D\uDC19",
            1100,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_arcade_goose",
            RewardCategory.CHARACTER,
            "Arcade Goose",
            "\uD83D\uDD79\uFE0F",
            1300,
            AvatarTier.LEGENDARY,
        ),
        // Epic — new skins
        RewardItem(
            "char_engineer_cat",
            RewardCategory.CHARACTER,
            "Engineer Cat",
            "\uD83D\uDC31",
            300,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_dj_hedgehog",
            RewardCategory.CHARACTER,
            "DJ Hedgehog",
            "\uD83E\uDD94",
            300,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_cyberpunk_bunny",
            RewardCategory.CHARACTER,
            "Cyberpunk Bunny",
            "\uD83D\uDC30",
            300,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_pirate_panda",
            RewardCategory.CHARACTER,
            "Pirate Panda",
            "\uD83D\uDC3C",
            300,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_samurai_fox",
            RewardCategory.CHARACTER,
            "Samurai Fox",
            "\uD83E\uDD8A",
            350,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_ninja_squirrel",
            RewardCategory.CHARACTER,
            "Ninja Squirrel",
            "\uD83D\uDC3F\uFE0F",
            350,
            AvatarTier.EPIC,
        ),
        // Legendary — new skins
        RewardItem(
            "char_wizard_owl",
            RewardCategory.CHARACTER,
            "Wizard Owl",
            "\uD83E\uDD89",
            750,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_elder_dragon",
            RewardCategory.CHARACTER,
            "Elder Dragon",
            "\uD83D\uDC09",
            800,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_steampunk_hamster",
            RewardCategory.CHARACTER,
            "Steampunk Hamster",
            "\uD83D\uDC39",
            850,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_robot_dog",
            RewardCategory.CHARACTER,
            "Robot Dog",
            "\uD83E\uDD16",
            900,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_royal_unicorn",
            RewardCategory.CHARACTER,
            "Royal Unicorn",
            "\uD83E\uDD84",
            1000,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_phoenix_butterfly",
            RewardCategory.CHARACTER,
            "Phoenix Butterfly",
            "\uD83E\uDD8B",
            1200,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_space_penguin",
            RewardCategory.CHARACTER,
            "Space Penguin",
            "\uD83D\uDC27",
            1500,
            AvatarTier.LEGENDARY,
        ),
        // \u2500\u2500 New expanded roster (batch 3) \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
        // Common
        RewardItem("char_raccoon", RewardCategory.CHARACTER, "Raccoon", "\uD83E\uDD9D", 45, AvatarTier.COMMON),
        RewardItem("char_koala", RewardCategory.CHARACTER, "Koala", "\uD83D\uDC28", 50, AvatarTier.COMMON),
        RewardItem("char_otter", RewardCategory.CHARACTER, "Otter", "\uD83E\uDDA6", 55, AvatarTier.COMMON),
        RewardItem("char_sloth", RewardCategory.CHARACTER, "Sloth", "\uD83E\uDDA5", 55, AvatarTier.COMMON),
        RewardItem("char_hedgehog", RewardCategory.CHARACTER, "Hedgehog", "\uD83E\uDD94", 60, AvatarTier.COMMON),
        RewardItem("char_flamingo", RewardCategory.CHARACTER, "Flamingo", "\uD83E\uDDA9", 65, AvatarTier.COMMON),
        // Rare
        RewardItem("char_red_panda", RewardCategory.CHARACTER, "Red Panda", "\uD83D\uDC3C", 130, AvatarTier.RARE),
        RewardItem("char_narwhal", RewardCategory.CHARACTER, "Narwhal", "\uD83D\uDC0B", 140, AvatarTier.RARE),
        RewardItem("char_axolotl", RewardCategory.CHARACTER, "Axolotl", "\uD83E\uDD8E", 150, AvatarTier.RARE),
        RewardItem("char_peacock", RewardCategory.CHARACTER, "Peacock", "\uD83E\uDD9A", 160, AvatarTier.RARE),
        RewardItem("char_arctic_fox", RewardCategory.CHARACTER, "Arctic Fox", "\uD83E\uDD8A", 175, AvatarTier.RARE),
        RewardItem("char_dolphin", RewardCategory.CHARACTER, "Dolphin", "\uD83D\uDC2C", 190, AvatarTier.RARE),
        // Epic \u2014 costume skins of the species above
        RewardItem(
            "char_astronaut_koala",
            RewardCategory.CHARACTER,
            "Astronaut Koala",
            "\uD83D\uDC28",
            320,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_chef_raccoon",
            RewardCategory.CHARACTER,
            "Chef Raccoon",
            "\uD83E\uDD9D",
            340,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_explorer_sloth",
            RewardCategory.CHARACTER,
            "Explorer Sloth",
            "\uD83E\uDDA5",
            360,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_knight_hedgehog",
            RewardCategory.CHARACTER,
            "Knight Hedgehog",
            "\uD83E\uDD94",
            380,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_pilot_narwhal",
            RewardCategory.CHARACTER,
            "Pilot Narwhal",
            "\uD83D\uDC0B",
            400,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_artist_flamingo",
            RewardCategory.CHARACTER,
            "Artist Flamingo",
            "\uD83E\uDDA9",
            420,
            AvatarTier.EPIC,
        ),
        RewardItem(
            "char_scientist_axolotl",
            RewardCategory.CHARACTER,
            "Scientist Axolotl",
            "\uD83E\uDD8E",
            450,
            AvatarTier.EPIC,
        ),
        // Legendary \u2014 new mythic creatures, no base-tier counterpart
        RewardItem(
            "char_crystal_stag",
            RewardCategory.CHARACTER,
            "Crystal Stag",
            "\uD83E\uDD8C",
            800,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_thunder_ram",
            RewardCategory.CHARACTER,
            "Thunder Ram",
            "\uD83D\uDC0F",
            850,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_moon_wolf",
            RewardCategory.CHARACTER,
            "Moon Wolf",
            "\uD83D\uDC3A",
            900,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_golden_griffin",
            RewardCategory.CHARACTER,
            "Golden Griffin",
            "\uD83E\uDD85",
            1050,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_abyss_kraken",
            RewardCategory.CHARACTER,
            "Abyss Kraken",
            "\uD83D\uDC19",
            1200,
            AvatarTier.LEGENDARY,
        ),
        RewardItem(
            "char_mythic_pegasus",
            RewardCategory.CHARACTER,
            "Mythic Pegasus",
            "\uD83E\uDD84",
            1500,
            AvatarTier.LEGENDARY,
        ),
        // Curated Star Squad roster (ages 8-9)
        RewardItem(
            "char_tide_otter",
            RewardCategory.CHARACTER,
            "Tide Otter",
            "\uD83E\uDDA6",
            145,
            AvatarTier.RARE,
            "Wave-riding river explorer",
        ),
        RewardItem(
            "char_scholar_owl",
            RewardCategory.CHARACTER,
            "Scholar Owl",
            "\uD83E\uDD89",
            165,
            AvatarTier.RARE,
            "Bookworm keeper of stories",
        ),
        RewardItem(
            "char_snow_leopard",
            RewardCategory.CHARACTER,
            "Snow Leopard",
            "\uD83D\uDC06",
            185,
            AvatarTier.RARE,
            "Swift mountain adventurer",
        ),
        RewardItem(
            "char_skater_fox",
            RewardCategory.CHARACTER,
            "Skater Fox",
            "\uD83E\uDD8A",
            340,
            AvatarTier.EPIC,
            "Cool cruiser with starry board",
        ),
        RewardItem(
            "char_cosmic_cat",
            RewardCategory.CHARACTER,
            "Cosmic Cat",
            "\uD83D\uDC31",
            380,
            AvatarTier.EPIC,
            "Stargazer in a nebula cape",
        ),
        RewardItem(
            "char_crystal_dragon",
            RewardCategory.CHARACTER,
            "Crystal Dragon",
            "\uD83D\uDC09",
            950,
            AvatarTier.LEGENDARY,
            "Shimmering amethyst guardian",
        ),
    )

    // ── Hats ──────────────────────────────────────────────────────────────────
    val hats = listOf(
        RewardItem("hat_none", RewardCategory.HAT, "None", "", 0, AvatarTier.STARTER),
        RewardItem("hat_tophat", RewardCategory.HAT, "Top Hat", "\uD83C\uDFA9", 0, AvatarTier.STARTER),
        RewardItem("hat_party", RewardCategory.HAT, "Party Hat", "\uD83E\uDD73", 0, AvatarTier.STARTER),
        RewardItem("hat_cap", RewardCategory.HAT, "Cool Cap", "\uD83E\uDDE2", 40, AvatarTier.COMMON),
        RewardItem("hat_beanie", RewardCategory.HAT, "Star Beanie", "\uD83E\uDDE3", 45, AvatarTier.COMMON),
        RewardItem("hat_cat_ears", RewardCategory.HAT, "Cat Ears", "\uD83D\uDC31", 60, AvatarTier.COMMON),
        RewardItem("hat_beret", RewardCategory.HAT, "Artist Beret", "\uD83C\uDFA8", 65, AvatarTier.COMMON),
        RewardItem("hat_flower", RewardCategory.HAT, "Flower Crown", "\uD83C\uDF38", 100, AvatarTier.RARE),
        RewardItem("hat_headphones", RewardCategory.HAT, "Headphones", "\uD83C\uDFA7", 110, AvatarTier.RARE),
        RewardItem("hat_crown", RewardCategory.HAT, "Crown", "\uD83D\uDC51", 120, AvatarTier.RARE),
        RewardItem("hat_explorer", RewardCategory.HAT, "Explorer Hat", "\uD83E\uDDED", 130, AvatarTier.RARE),
        RewardItem("hat_tiara", RewardCategory.HAT, "Crystal Tiara", "\uD83D\uDC8E", 160, AvatarTier.RARE),
        RewardItem("hat_graduation", RewardCategory.HAT, "Scholar Cap", "\uD83C\uDF93", 180, AvatarTier.RARE),
        RewardItem("hat_wizard", RewardCategory.HAT, "Wizard Hat", "\uD83E\uDDD9", 300, AvatarTier.EPIC),
        RewardItem("hat_maple_crown", RewardCategory.HAT, "Maple Crown", "\uD83C\uDF41", 320, AvatarTier.EPIC),
    )

    // ── Face accessories ───────────────────────────────────────────────────────
    val faceAccessories = listOf(
        RewardItem("face_none", RewardCategory.FACE, "None", "", 0, AvatarTier.STARTER),
        RewardItem("face_shades", RewardCategory.FACE, "Sunglasses", "\uD83D\uDD76\uFE0F", 0, AvatarTier.STARTER),
        RewardItem("face_glasses", RewardCategory.FACE, "Round Glasses", "\uD83D\uDC53", 40, AvatarTier.COMMON),
        RewardItem("face_star", RewardCategory.FACE, "Star Sticker", "\u2B50", 55, AvatarTier.COMMON),
        RewardItem("face_mask", RewardCategory.FACE, "Mask", "\uD83C\uDFAD", 75, AvatarTier.COMMON),
        RewardItem("face_heart", RewardCategory.FACE, "Heart Glasses", "\u2764\uFE0F", 110, AvatarTier.RARE),
        RewardItem("face_maple_blush", RewardCategory.FACE, "Maple Blush", "\uD83C\uDF41", 125, AvatarTier.RARE),
        RewardItem("face_monocle", RewardCategory.FACE, "Monocle", "\uD83E\uDDD0", 150, AvatarTier.RARE),
    )

    // ── Outfits ────────────────────────────────────────────────────────────────
    val outfits = listOf(
        RewardItem("outfit_none", RewardCategory.OUTFIT, "None", "", 0, AvatarTier.STARTER),
        RewardItem("outfit_scarf", RewardCategory.OUTFIT, "Cozy Scarf", "\uD83E\uDDE3", 40, AvatarTier.COMMON),
        RewardItem("outfit_bowtie", RewardCategory.OUTFIT, "Bowtie", "\uD83C\uDF80", 50, AvatarTier.COMMON),
        RewardItem("outfit_medal", RewardCategory.OUTFIT, "Gold Medal", "\uD83C\uDFC5", 70, AvatarTier.COMMON),
        RewardItem("outfit_cape", RewardCategory.OUTFIT, "Hero Cape", "\uD83E\uDDB8", 120, AvatarTier.RARE),
        RewardItem("outfit_lab_coat", RewardCategory.OUTFIT, "Science Coat", "\uD83E\uDD7C", 150, AvatarTier.RARE),
        RewardItem("outfit_tuxedo", RewardCategory.OUTFIT, "Tuxedo", "\uD83E\uDD35", 180, AvatarTier.RARE),
        RewardItem("outfit_superhero", RewardCategory.OUTFIT, "Super Suit", "\u26A1", 350, AvatarTier.EPIC),
    )

    // ── Pets ──────────────────────────────────────────────────────────────────
    val pets = listOf(
        RewardItem("pet_none", RewardCategory.PET, "None", "", 0, AvatarTier.STARTER),
        RewardItem("pet_chick", RewardCategory.PET, "Chick", "\uD83D\uDC25", 0, AvatarTier.STARTER),
        RewardItem("pet_hamster", RewardCategory.PET, "Hamster", "\uD83D\uDC39", 45, AvatarTier.COMMON),
        RewardItem("pet_ladybug", RewardCategory.PET, "Ladybug", "\uD83D\uDC1E", 55, AvatarTier.COMMON),
        RewardItem("pet_fish", RewardCategory.PET, "Fish", "\uD83D\uDC20", 60, AvatarTier.COMMON),
        RewardItem("pet_raccoon", RewardCategory.PET, "Raccoon", "\uD83E\uDD9D", 110, AvatarTier.RARE),
        RewardItem(
            "pet_polar_bear",
            RewardCategory.PET,
            "Polar Cub",
            "\uD83D\uDC3B\u200D\u2744\uFE0F",
            150,
            AvatarTier.RARE,
        ),
        RewardItem("pet_narwhal", RewardCategory.PET, "Narwhal", "\uD83D\uDC0B", 320, AvatarTier.EPIC),
    )

    // ── Themes ────────────────────────────────────────────────────────────────
    val themes = listOf(
        RewardItem(
            "theme_sunset",
            RewardCategory.THEME,
            "Sunset",
            "\uD83C\uDF05",
            0,
            AvatarTier.STARTER,
            "Warm orange tones (default)",
        ),
        RewardItem(
            "theme_ocean",
            RewardCategory.THEME,
            "Ocean",
            "\uD83C\uDF0A",
            100,
            AvatarTier.RARE,
            "Cool blue waves",
        ),
        RewardItem(
            "theme_forest",
            RewardCategory.THEME,
            "Forest",
            "\uD83C\uDF32",
            100,
            AvatarTier.RARE,
            "Fresh green vibes",
        ),
        RewardItem(
            "theme_arctic",
            RewardCategory.THEME,
            "Arctic",
            "\u2744\uFE0F",
            120,
            AvatarTier.RARE,
            "Icy cyan cool",
        ),
        RewardItem(
            "theme_maple",
            RewardCategory.THEME,
            "Maple",
            "\uD83C\uDF41",
            150,
            AvatarTier.RARE,
            "Autumn red and gold",
        ),
        RewardItem(
            "theme_candy",
            RewardCategory.THEME,
            "Candy",
            "\uD83C\uDF6C",
            200,
            AvatarTier.RARE,
            "Sweet pink tones",
        ),
        RewardItem(
            "theme_galaxy",
            RewardCategory.THEME,
            "Galaxy",
            "\uD83C\uDF0C",
            350,
            AvatarTier.EPIC,
            "Dark purple cosmos",
        ),
    )

    // ── Effects ───────────────────────────────────────────────────────────────
    val effects = listOf(
        RewardItem(
            "effect_confetti",
            RewardCategory.EFFECT,
            "Confetti",
            "\uD83C\uDF89",
            0,
            AvatarTier.STARTER,
            "Classic celebration",
        ),
        RewardItem(
            "effect_stars",
            RewardCategory.EFFECT,
            "Star Shower",
            "\u2B50",
            50,
            AvatarTier.COMMON,
            "Raining stars",
        ),
        RewardItem(
            "effect_fireworks",
            RewardCategory.EFFECT,
            "Fireworks",
            "\uD83C\uDF86",
            75,
            AvatarTier.COMMON,
            "Light up the sky",
        ),
        RewardItem(
            "effect_rainbow",
            RewardCategory.EFFECT,
            "Rainbow Burst",
            "\uD83C\uDF08",
            100,
            AvatarTier.RARE,
            "Colorful rainbow",
        ),
        RewardItem(
            "effect_maple_storm",
            RewardCategory.EFFECT,
            "Maple Storm",
            "\uD83C\uDF41",
            120,
            AvatarTier.RARE,
            "Leaves in the wind",
        ),
        RewardItem(
            "effect_rockstar",
            RewardCategory.EFFECT,
            "Rock Star",
            "\uD83C\uDFB8",
            150,
            AvatarTier.RARE,
            "Rock and roll",
        ),
        RewardItem(
            "effect_champion",
            RewardCategory.EFFECT,
            "Champion",
            "\uD83C\uDFC6",
            200,
            AvatarTier.RARE,
            "Victory moment",
        ),
        RewardItem(
            "effect_unicorn",
            RewardCategory.EFFECT,
            "Unicorn Dance",
            "\uD83E\uDD84",
            350,
            AvatarTier.EPIC,
            "Magical sparkles",
        ),
        RewardItem(
            "effect_dragon",
            RewardCategory.EFFECT,
            "Dragon Fire",
            "\uD83D\uDD25",
            500,
            AvatarTier.EPIC,
            "Breathe fire",
        ),
    )

    // ── Sounds ────────────────────────────────────────────────────────────────
    val sounds = listOf(
        RewardItem("sound_chime", RewardCategory.SOUND, "Chime", "\uD83D\uDD14", 0, AvatarTier.STARTER, "Gentle chime"),
        RewardItem(
            "sound_goose",
            RewardCategory.SOUND,
            "Goose Honk",
            "\uD83E\uDD9A",
            35,
            AvatarTier.COMMON,
            "Classic Canadian",
        ),
        RewardItem(
            "sound_musical",
            RewardCategory.SOUND,
            "Musical",
            "\uD83C\uDFB5",
            50,
            AvatarTier.COMMON,
            "Musical notes",
        ),
        RewardItem(
            "sound_fanfare",
            RewardCategory.SOUND,
            "Fanfare",
            "\uD83C\uDFBA",
            75,
            AvatarTier.COMMON,
            "Trumpet fanfare",
        ),
        RewardItem(
            "sound_arcade",
            RewardCategory.SOUND,
            "Arcade",
            "\uD83C\uDFAE",
            100,
            AvatarTier.RARE,
            "Retro arcade",
        ),
    )

    // ── Titles ────────────────────────────────────────────────────────────────
    val titles = listOf(
        RewardItem(
            "title_rising_star",
            RewardCategory.TITLE,
            "Rising Star",
            "\uD83C\uDF1F",
            0,
            AvatarTier.STARTER,
            "Earn 100 stars",
        ),
        RewardItem(
            "title_word_wizard",
            RewardCategory.TITLE,
            "Word Wizard",
            "\uD83D\uDCDD",
            0,
            AvatarTier.STARTER,
            "Master 25 words",
        ),
        RewardItem(
            "title_speed_demon",
            RewardCategory.TITLE,
            "Speed Demon",
            "\u26A1",
            0,
            AvatarTier.STARTER,
            "Avg response < 3s",
        ),
        RewardItem(
            "title_streak_champion",
            RewardCategory.TITLE,
            "Streak Champion",
            "\uD83D\uDD25",
            0,
            AvatarTier.STARTER,
            "7-day streak",
        ),
        RewardItem(
            "title_perfect_scholar",
            RewardCategory.TITLE,
            "Perfect Scholar",
            "\uD83C\uDFC6",
            0,
            AvatarTier.STARTER,
            "100% on 10 sessions",
        ),
        RewardItem(
            "title_star_collector",
            RewardCategory.TITLE,
            "Star Collector",
            "\uD83D\uDC8E",
            0,
            AvatarTier.STARTER,
            "Earn 5,000 stars",
        ),
        RewardItem(
            "title_polyglot",
            RewardCategory.TITLE,
            "Polyglot",
            "\uD83C\uDF0D",
            0,
            AvatarTier.STARTER,
            "Practice in 3 languages",
        ),
        RewardItem(
            "title_grand_master",
            RewardCategory.TITLE,
            "Grand Master",
            "\uD83C\uDF93",
            0,
            AvatarTier.STARTER,
            "Unlock all titles",
        ),
        RewardItem(
            "title_true_north",
            RewardCategory.TITLE,
            "True North",
            "\uD83C\uDDE8\uD83C\uDDE6",
            0,
            AvatarTier.STARTER,
            "Complete a challenge session",
        ),
        RewardItem(
            "title_mix_master",
            RewardCategory.TITLE,
            "Mix Master",
            "\uD83C\uDFA7",
            0,
            AvatarTier.STARTER,
            "Complete 5 challenge sessions",
        ),
    )

    /** All avatar-category items (hats + face + outfits + pets). */
    val avatarItems: List<RewardItem>
        get() = hats + faceAccessories + outfits + pets

    /** All purchasable items across every category. */
    val allItems: List<RewardItem>
        get() = characterItems + avatarItems + themes + effects + sounds + titles

    /** Items that come free for new players. */
    val starterItemIds = setOf(
        "char_bunny", "char_squirrel", "char_dog",
        "hat_none", "hat_tophat", "hat_party",
        "face_none", "face_shades",
        "outfit_none",
        "pet_none", "pet_chick",
        "theme_sunset",
        "effect_confetti",
        "sound_chime",
    )

    /** Convert a character body ID (e.g. "fox") to its reward item ID (e.g. "char_fox"). */
    fun characterRewardId(bodyId: String): String = "char_$bodyId"

    /** Check if a character body is owned (free or purchased). */
    fun isCharacterOwned(
        bodyId: String,
        ownedItemIds: Set<String>,
    ): Boolean = characterRewardId(bodyId) in ownedItemIds

    /** Get the RewardItem for a character by its body ID. */
    fun getCharacterItem(bodyId: String): RewardItem? =
        characterItems.firstOrNull { it.id == characterRewardId(bodyId) }

    fun getItemsByCategory(category: RewardCategory): List<RewardItem> = allItems.filter { it.category == category }

    fun getItemById(id: String): RewardItem? = allItems.firstOrNull { it.id == id }

    fun isStarterItem(itemId: String): Boolean = itemId in starterItemIds

    /** Get all items of a specific tier across all categories. */
    fun getItemsByTier(tier: AvatarTier): List<RewardItem> = allItems.filter { it.tier == tier }
}

data class CharacterBody(val id: String, val name: String, val emoji: String)
