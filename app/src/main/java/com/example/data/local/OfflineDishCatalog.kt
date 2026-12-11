package com.example.data.local

import com.example.model.AnalysisEngine
import com.example.model.DishItem
import com.example.model.SampleMenuPreset
import com.example.model.ScannedMenu
import java.util.UUID

data class OfflineDishEntry(
    val id: String,
    val country: String,
    val languageName: String,
    val languageCode: String,
    val localName: String,
    val aliases: List<String>,
    val englishName: String,
    val pronunciation: String,
    val category: String,
    val typicalPrice: String,
    val culturalExplanation: String,
    val referenceVisualDescription: String,
    val hiddenIngredients: List<String>,
    val allergenTags: List<String>,
    val spiceLevel: Int,
    val orderPhraseLocal: String,
    val orderPhrasePhonetic: String
)

/**
 * Bundled on-device Cultural Dish Knowledge Base & Allergen Matcher.
 * Serves two critical roles:
 * 1) Instant Offline Phrasebook & Cultural Guide with zero network needed.
 * 2) Tier-4 Fallback Engine when upstream AI API quotas hit 429 or the traveler has no signal.
 */
object OfflineDishCatalog {

    val supportedCountries: List<String> = listOf(
        "All", "Japan", "Vietnam", "Mexico", "France", "Italy", "Thailand", "Korea"
    )

    val sampleMenuPresets: List<SampleMenuPreset> = listOf(
        SampleMenuPreset(
            id = "preset_tokyo_izakaya",
            title = "Shinjuku Lantern Izakaya",
            cityCountry = "Tokyo, Japan",
            languageName = "Japanese",
            languageCode = "ja-JP",
            cuisineType = "Japanese Izakaya",
            rawMenuText = """
                お食事 (Dishes)
                親子丼 980円
                豚骨ラーメン 1150円
                天ぷら定食 1400円
                焼き鳥 (5串) 950円
                たこ焼き 680円
                おつまみ (Small Plates)
                枝豆 420円
                冷奴 450円
                揚げ出し豆腐 600円
                甘味 (Desserts)
                抹茶パフェ 750円
                黒蜜きな粉アイス 550円
            """.trimIndent(),
            hasRealPhotoDrawable = true
        ),
        SampleMenuPreset(
            id = "preset_hanoi_street",
            title = "Quán Ăn Phố Cổ",
            cityCountry = "Hanoi, Vietnam",
            languageName = "Vietnamese",
            languageCode = "vi-VN",
            cuisineType = "Northern Vietnamese",
            rawMenuText = """
                Bún chả Hà Nội - 55.000đ
                Phở bò tái chín - 60.000đ
                Chả cá Lã Vọng - 140.000đ
                Gỏi cuốn tôm thịt - 45.000đ
                Bánh xèo miền Trung - 50.000đ
                Cà phê trứng - 35.000đ
            """.trimIndent()
        ),
        SampleMenuPreset(
            id = "preset_oaxaca_fonda",
            title = "Fonda La Abuela",
            cityCountry = "Oaxaca, Mexico",
            languageName = "Spanish",
            languageCode = "es-MX",
            cuisineType = "Oaxacan Mexican",
            rawMenuText = """
                Mole Negro con Pollo - $195 MXN
                Tlayuda con Tasajo y Quesillo - $155 MXN
                Tacos al Pastor (3 pzas) - $85 MXN
                Esquites con Epazote - $55 MXN
                Agua de Horchata con Tuna - $45 MXN
            """.trimIndent()
        ),
        SampleMenuPreset(
            id = "preset_lyon_bouchon",
            title = "Bouchon des Halles",
            cityCountry = "Lyon, France",
            languageName = "French",
            languageCode = "fr-FR",
            cuisineType = "Lyonnaise Bistro",
            rawMenuText = """
                Quenelle de Brochet Sauce Nantua - 21€
                Boeuf Bourguignon - 24€
                Salade Lyonnaise - 14€
                Ratatouille Provençale - 16€
                Crème Brûlée à la Vanille - 9€
            """.trimIndent()
        )
    )

    val entries: List<OfflineDishEntry> = listOf(
        // JAPAN
        OfflineDishEntry(
            id = "ja_oyakodon",
            country = "Japan",
            languageName = "Japanese",
            languageCode = "ja-JP",
            localName = "親子丼",
            aliases = listOf("oyakodon", "oyako-don", "親子丼"),
            englishName = "Chicken & Egg Rice Bowl",
            pronunciation = "oh-yah-koh-dohn",
            category = "Mains",
            typicalPrice = "¥980",
            culturalExplanation = "Literally 'parent-and-child bowl': tender chicken simmered with sweet onion in savory dashi-soy broth, folded into silky half-set egg over steamed rice.",
            referenceVisualDescription = "Deep ceramic bowl of glossy golden egg ribbons enveloping bite-sized chicken over white rice, garnished with green mitsuba herb or scallion.",
            hiddenIngredients = listOf("Bonito fish dashi stock", "Soy sauce (wheat/gluten)", "Mirin sweet rice wine (trace alcohol)"),
            allergenTags = listOf("CHICKEN", "MEAT", "EGGS", "FISH", "GLUTEN", "SOY", "ALCOHOL"),
            spiceLevel = 0,
            orderPhraseLocal = "親子丼をひとつお願いします。",
            orderPhrasePhonetic = "Oh-yah-koh-dohn oh hee-toh-tsu oh-neh-gai shee-masu."
        ),
        OfflineDishEntry(
            id = "ja_tonkotsu",
            country = "Japan",
            languageName = "Japanese",
            languageCode = "ja-JP",
            localName = "豚骨ラーメン",
            aliases = listOf("tonkotsu", "ramen", "豚骨ラーメン", "ラーメン"),
            englishName = "Rich Pork Bone Ramen",
            pronunciation = "tohn-koh-tsu rah-men",
            category = "Mains",
            typicalPrice = "¥1,150",
            culturalExplanation = "Fukuoka-style noodles in a velvety, collagen-rich broth boiled from pork bones for 12+ hours. Slurping loudly is polite and cools the noodles.",
            referenceVisualDescription = "Creamy ivory-tan broth topped with seared pork belly chashu, wood-ear mushrooms, soft marinated egg, scallions, and thin springy wheat noodles.",
            hiddenIngredients = listOf("Pork bone marrow broth & lard", "Wheat alkaline noodles", "Soy tare (wheat/soy)", "Soft-boiled egg"),
            allergenTags = listOf("PORK", "MEAT", "GLUTEN", "EGGS", "SOY"),
            spiceLevel = 0,
            orderPhraseLocal = "豚骨ラーメンをひとつお願いします。",
            orderPhrasePhonetic = "Tohn-koh-tsu rah-men oh hee-toh-tsu oh-neh-gai shee-masu."
        ),
        OfflineDishEntry(
            id = "ja_tempura",
            country = "Japan",
            languageName = "Japanese",
            languageCode = "ja-JP",
            localName = "天ぷら定食",
            aliases = listOf("tempura", "天ぷら", "天ぷら定食"),
            englishName = "Tempura Set Meal",
            pronunciation = "tem-poo-rah teh-shoh-koo",
            category = "Mains",
            typicalPrice = "¥1,400",
            culturalExplanation = "Feather-light, lace-crisp battered shrimp and seasonal vegetables served as a complete tray with rice, miso soup, pickles, and warm dipping broth.",
            referenceVisualDescription = "Bamboo rack holding golden-pale crisp prawns, sweet potato, eggplant, and shiso leaf beside bowls of steamed rice, miso soup, and grated daikon radish.",
            hiddenIngredients = listOf("Prawns/shrimp (shellfish)", "Wheat flour & egg batter", "Bonito dashi in dipping sauce & miso soup"),
            allergenTags = listOf("SHELLFISH", "FISH", "GLUTEN", "EGGS", "SOY"),
            spiceLevel = 0,
            orderPhraseLocal = "天ぷら定食をひとつお願いします。",
            orderPhrasePhonetic = "Tem-poo-rah teh-shoh-koo oh hee-toh-tsu oh-neh-gai shee-masu."
        ),
        OfflineDishEntry(
            id = "ja_yakitori",
            country = "Japan",
            languageName = "Japanese",
            languageCode = "ja-JP",
            localName = "焼き鳥 (5串)",
            aliases = listOf("yakitori", "焼き鳥", "焼鳥"),
            englishName = "Charcoal-Grilled Chicken Skewers",
            pronunciation = "yah-kee-toh-ree",
            category = "Mains",
            typicalPrice = "¥950",
            culturalExplanation = "Bite-sized cuts of chicken grilled over white binchotan charcoal, seasoned either with sea salt (shio) or glossy sweet-savory soy glaze (tare). Ideal for sharing.",
            referenceVisualDescription = "Five bamboo skewers glistening with smoky char marks—thigh with scallion, chicken skin, and tender meatballs—served with a wedge of lemon or shichimi chili.",
            hiddenIngredients = listOf("Tare glaze contains soy sauce (wheat) and mirin (alcohol)"),
            allergenTags = listOf("CHICKEN", "MEAT", "GLUTEN", "SOY", "ALCOHOL"),
            spiceLevel = 0,
            orderPhraseLocal = "焼き鳥をひと皿お願いします。",
            orderPhrasePhonetic = "Yah-kee-toh-ree oh hee-toh-sah-rah oh-neh-gai shee-masu."
        ),
        OfflineDishEntry(
            id = "ja_takoyaki",
            country = "Japan",
            languageName = "Japanese",
            languageCode = "ja-JP",
            localName = "たこ焼き",
            aliases = listOf("takoyaki", "たこ焼き", "タコヤキ"),
            englishName = "Savory Octopus Batter Balls",
            pronunciation = "tah-koh-yah-kee",
            category = "Starters",
            typicalPrice = "¥680",
            culturalExplanation = "Osaka's iconic street snack: crisp golden spheres with a molten, custard-soft center around diced tender octopus. Very hot inside—bite cautiously!",
            referenceVisualDescription = "Six round golden balls brushed with dark tangy sauce, zigzagged with mayo, and topped with dancing paper-thin bonito flakes and green nori.",
            hiddenIngredients = listOf("Octopus & dried bonito fish flakes", "Wheat batter & egg", "Mayonnaise (egg)"),
            allergenTags = listOf("SHELLFISH", "FISH", "GLUTEN", "EGGS", "SOY"),
            spiceLevel = 0,
            orderPhraseLocal = "たこ焼きをひとつお願いします。",
            orderPhrasePhonetic = "Tah-koh-yah-kee oh hee-toh-tsu oh-neh-gai shee-masu."
        ),
        OfflineDishEntry(
            id = "ja_edamame",
            country = "Japan",
            languageName = "Japanese",
            languageCode = "ja-JP",
            localName = "枝豆",
            aliases = listOf("edamame", "枝豆"),
            englishName = "Salted Steamed Young Soybeans",
            pronunciation = "eh-dah-mah-meh",
            category = "Starters",
            typicalPrice = "¥420",
            culturalExplanation = "Classic izakaya table starter served warm or chilled in the pod with flaky sea salt. Pop the beans directly from the pod with your teeth; don't eat the fuzzy shell.",
            referenceVisualDescription = "Small ceramic dish piled high with bright emerald-green soybean pods lightly dusted with coarse white salt crystals.",
            hiddenIngredients = listOf("Soybeans only (naturally vegan and gluten-free)"),
            allergenTags = listOf("SOY"),
            spiceLevel = 0,
            orderPhraseLocal = "枝豆をひとつお願いします。",
            orderPhrasePhonetic = "Eh-dah-mah-meh oh hee-toh-tsu oh-neh-gai shee-masu."
        ),
        OfflineDishEntry(
            id = "ja_hiyayakko",
            country = "Japan",
            languageName = "Japanese",
            languageCode = "ja-JP",
            localName = "冷奴",
            aliases = listOf("hiyayakko", "冷奴"),
            englishName = "Chilled Silken Tofu",
            pronunciation = "hee-yah-yah-koh",
            category = "Starters",
            typicalPrice = "¥450",
            culturalExplanation = "Refreshing block of chilled silken tofu topped with grated ginger, scallions, and shaved bonito flakes; drizzle lightly with soy sauce before eating.",
            referenceVisualDescription = "Neat white cube of glossy chilled tofu crowned with finely sliced green onions, golden ginger mound, and wispy pink-brown bonito shavings.",
            hiddenIngredients = listOf("Often topped with dried bonito fish flakes (ask for 'katsuobushi nuki' for vegan)", "Soy sauce contains wheat"),
            allergenTags = listOf("SOY", "FISH", "GLUTEN"),
            spiceLevel = 0,
            orderPhraseLocal = "冷奴をひとつお願いします。",
            orderPhrasePhonetic = "Hee-yah-yah-koh oh hee-toh-tsu oh-neh-gai shee-masu."
        ),
        OfflineDishEntry(
            id = "ja_agedashi",
            country = "Japan",
            languageName = "Japanese",
            languageCode = "ja-JP",
            localName = "揚げ出し豆腐",
            aliases = listOf("agedashi", "揚げ出し豆腐"),
            englishName = "Crisp Fried Tofu in Warm Broth",
            pronunciation = "ah-geh-dah-shee toh-foo",
            category = "Starters",
            typicalPrice = "¥600",
            culturalExplanation = "Silken tofu dusted in potato starch and flash-fried so the delicate crust soaks up a warm savory tentsuyu broth.",
            referenceVisualDescription = "Two golden-crusted tofu blocks sitting in shallow amber broth with grated daikon radish, fresh ginger, and green scallions.",
            hiddenIngredients = listOf("Broth typically contains bonito fish dashi, soy sauce (wheat), and mirin"),
            allergenTags = listOf("SOY", "FISH", "GLUTEN", "ALCOHOL"),
            spiceLevel = 0,
            orderPhraseLocal = "揚げ出し豆腐をひとつお願いします。",
            orderPhrasePhonetic = "Ah-geh-dah-shee toh-foo oh hee-toh-tsu oh-neh-gai shee-masu."
        ),
        OfflineDishEntry(
            id = "ja_matcha_parfait",
            country = "Japan",
            languageName = "Japanese",
            languageCode = "ja-JP",
            localName = "抹茶パフェ",
            aliases = listOf("matcha parfait", "抹茶パフェ", "パフェ"),
            englishName = "Kyoto Matcha Green Tea Parfait",
            pronunciation = "mah-chah pah-feh",
            category = "Desserts",
            typicalPrice = "¥750",
            culturalExplanation = "Layered café dessert balancing bittersweet stone-ground Uji matcha ice cream with chewy shiratama mochi balls, sweet red bean paste, and whipped cream.",
            referenceVisualDescription = "Tall glass layered with vibrant green matcha gelato, white cream swirls, dark glossy red beans, translucent tea jelly cubes, and a crispy wafer.",
            hiddenIngredients = listOf("Dairy cream & ice cream", "Wafer/sponge layer often contains wheat & egg"),
            allergenTags = listOf("DAIRY", "GLUTEN", "EGGS"),
            spiceLevel = 0,
            orderPhraseLocal = "抹茶パフェをひとつお願いします。",
            orderPhrasePhonetic = "Mah-chah pah-feh oh hee-toh-tsu oh-neh-gai shee-masu."
        ),
        OfflineDishEntry(
            id = "ja_kuromitsu",
            country = "Japan",
            languageName = "Japanese",
            languageCode = "ja-JP",
            localName = "黒蜜きな粉アイス",
            aliases = listOf("kuromitsu", "kinako", "黒蜜きな粉アイス"),
            englishName = "Roasted Soy Flour & Black Sugar Ice Cream",
            pronunciation = "koo-roh-mee-tsu kee-nah-koh eye-su",
            category = "Desserts",
            typicalPrice = "¥550",
            culturalExplanation = "Classic Japanese dessert pairing creamy vanilla ice cream with nutty roasted soybean flour (kinako) and rich Okinawan brown-sugar syrup.",
            referenceVisualDescription = "Scoop of ivory ice cream dusted with warm golden tan kinako powder and drizzled with dark molasses-like syrup.",
            hiddenIngredients = listOf("Dairy cream", "Roasted soybean powder (soy)"),
            allergenTags = listOf("DAIRY", "SOY"),
            spiceLevel = 0,
            orderPhraseLocal = "黒蜜きな粉アイスをひとつお願いします。",
            orderPhrasePhonetic = "Koo-roh-mee-tsu kee-nah-koh eye-su oh hee-toh-tsu oh-neh-gai shee-masu."
        ),

        // VIETNAM
        OfflineDishEntry(
            id = "vi_buncha",
            country = "Vietnam",
            languageName = "Vietnamese",
            languageCode = "vi-VN",
            localName = "Bún chả Hà Nội",
            aliases = listOf("bún chả", "bun cha"),
            englishName = "Hanoi Charcoal-Grilled Pork & Vermicelli",
            pronunciation = "boon chah hah-noy",
            category = "Mains",
            typicalPrice = "55.000đ",
            culturalExplanation = "Hanoi's lunchtime treasure: smoky caramelized pork patties and belly slices served submerged inside a warm sweet-tangy dipping broth with pickled green papaya. Dunk cool rice noodles and fresh herbs into the bowl.",
            referenceVisualDescription = "A steaming amber bowl floating with charred pork patties and crunchy papaya slices, paired with a woven plate of snowy rice vermicelli and a mountain of mint, perilla, and lettuce.",
            hiddenIngredients = listOf("Dipping broth is based on fermented fish sauce (nước mắm)", "Pork belly & ground pork"),
            allergenTags = listOf("PORK", "MEAT", "FISH"),
            spiceLevel = 1,
            orderPhraseLocal = "Cho tôi một suất bún chả nhé.",
            orderPhrasePhonetic = "Chaw toy moht swaht boon chah nyeh."
        ),
        OfflineDishEntry(
            id = "vi_phobo",
            country = "Vietnam",
            languageName = "Vietnamese",
            languageCode = "vi-VN",
            localName = "Phở bò tái chín",
            aliases = listOf("phở bò", "pho bo", "phở"),
            englishName = "Hanoi Beef Noodle Soup (Rare & Brisket)",
            pronunciation = "fuh baw tai cheen",
            category = "Mains",
            typicalPrice = "60.000đ",
            culturalExplanation = "Clear, deeply aromatic beef bone broth simmered with charred ginger, star anise, and cinnamon over flat rice noodles. Add a squeeze of lime and pickled garlic vinegar to taste.",
            referenceVisualDescription = "Large porcelain bowl of translucent golden broth with flat white rice noodles, rosy thinly sliced beef, tender brisket, and emerald scallion ribbons.",
            hiddenIngredients = listOf("Beef marrow bone stock", "Seasoned with fish sauce (nước mắm)"),
            allergenTags = listOf("BEEF", "MEAT", "FISH"),
            spiceLevel = 0,
            orderPhraseLocal = "Cho tôi một bát phở bò tái chín.",
            orderPhrasePhonetic = "Chaw toy moht baht fuh baw tai cheen."
        ),
        OfflineDishEntry(
            id = "vi_chaca",
            country = "Vietnam",
            languageName = "Vietnamese",
            languageCode = "vi-VN",
            localName = "Chả cá Lã Vọng",
            aliases = listOf("chả cá", "cha ca"),
            englishName = "Turmeric Sizzling Fish with Dill & Peanuts",
            pronunciation = "chah kah lah vawng",
            category = "Mains",
            typicalPrice = "140.000đ",
            culturalExplanation = "Historic Hanoi specialty cooked right at your table in a sizzling skillet: turmeric-marinated catfish tossed with heaps of fresh dill and scallions, topped with roasted peanuts.",
            referenceVisualDescription = "Cast-iron skillet sizzling with golden turmeric fish chunks buried in bright green dill and scallions, served with vermicelli, toasted peanuts, and dipping sauce.",
            hiddenIngredients = listOf("Roasted peanuts garnish", "Traditional dip is fermented shrimp paste (mắm tôm) — ask for fish sauce instead if milder preferred"),
            allergenTags = listOf("FISH", "SHELLFISH", "PEANUTS"),
            spiceLevel = 1,
            orderPhraseLocal = "Cho tôi một phần chả cá Lã Vọng.",
            orderPhrasePhonetic = "Chaw toy moht fuhn chah kah lah vawng."
        ),
        OfflineDishEntry(
            id = "vi_goicuon",
            country = "Vietnam",
            languageName = "Vietnamese",
            languageCode = "vi-VN",
            localName = "Gỏi cuốn tôm thịt",
            aliases = listOf("gỏi cuốn", "goi cuon", "spring roll"),
            englishName = "Fresh Shrimp & Herb Rice Paper Rolls",
            pronunciation = "goy kwoon tohm teet",
            category = "Starters",
            typicalPrice = "45.000đ",
            culturalExplanation = "Unfried, refreshing hand-wrapped rice paper rolls stuffed with poached shrimp, sliced pork, rice noodles, and aromatic herbs—eaten by hand dipped in savory hoisin-peanut sauce.",
            referenceVisualDescription = "Two translucent plump rolls revealing pink tiger prawns and vibrant green chives inside, accompanied by thick nutty brown dipping sauce sprinkled with crushed peanuts.",
            hiddenIngredients = listOf("Dipping sauce almost always contains peanuts & hoisin (soy/wheat)", "Contains both shrimp and pork"),
            allergenTags = listOf("SHELLFISH", "PORK", "MEAT", "PEANUTS", "SOY", "GLUTEN"),
            spiceLevel = 0,
            orderPhraseLocal = "Cho tôi một đĩa gỏi cuốn.",
            orderPhrasePhonetic = "Chaw toy moht dee-ah goy kwoon."
        ),
        OfflineDishEntry(
            id = "vi_banhxeo",
            country = "Vietnam",
            languageName = "Vietnamese",
            languageCode = "vi-VN",
            localName = "Bánh xèo miền Trung",
            aliases = listOf("bánh xèo", "banh xeo"),
            englishName = "Crispy Turmeric Sizzling Crepe",
            pronunciation = "bahn seh-oh mee-en troong",
            category = "Mains",
            typicalPrice = "50.000đ",
            culturalExplanation = "Named for the loud sizzle ('xèo') when turmeric-tinted rice batter hits a blazing skillet. Stuffed with shrimp, pork slices, and bean sprouts—tear a piece, wrap it in rice paper and leafy greens, and dip in tangy fish sauce.",
            referenceVisualDescription = "Golden, lace-edged folded crepe bursting with plump prawns and crunchy bean sprouts, served beside crisp mustard greens, rice paper sheets, and sweet chili dipping sauce.",
            hiddenIngredients = listOf("Dipping sauce uses fish sauce (nước mắm) or peanut-fermented soy sauce", "Contains both shrimp and pork belly", "Batter is rice flour (gluten-free) tinted with coconut milk"),
            allergenTags = listOf("SHELLFISH", "PORK", "MEAT", "FISH", "PEANUTS"),
            spiceLevel = 1,
            orderPhraseLocal = "Cho tôi một phần bánh xèo miền Trung nhé.",
            orderPhrasePhonetic = "Chaw toy moht fuhn bahn seh-oh mee-en troong nyeh."
        ),
        OfflineDishEntry(
            id = "vi_caphetrung",
            country = "Vietnam",
            languageName = "Vietnamese",
            languageCode = "vi-VN",
            localName = "Cà phê trứng",
            aliases = listOf("cà phê trứng", "ca phe trung", "egg coffee"),
            englishName = "Hanoi Whipped Egg Coffee",
            pronunciation = "kah feh troong",
            category = "Drinks",
            typicalPrice = "35.000đ",
            culturalExplanation = "Invented in 1946 Hanoi during a milk shortage: dark robusta phin coffee crowned with a velvety tiramisu-like custard whipped from egg yolk and sweetened condensed milk.",
            referenceVisualDescription = "Small glass set in a warm water saucer, layered with dark espresso underneath a thick, glossy pale-gold foam cloud dusted with cocoa.",
            hiddenIngredients = listOf("Raw/lightly tempered egg yolk foam", "Sweetened condensed milk (dairy)"),
            allergenTags = listOf("EGGS", "DAIRY"),
            spiceLevel = 0,
            orderPhraseLocal = "Cho tôi một ly cà phê trứng nóng.",
            orderPhrasePhonetic = "Chaw toy moht lee kah feh troong nawng."
        ),

        // MEXICO
        OfflineDishEntry(
            id = "es_mole_negro",
            country = "Mexico",
            languageName = "Spanish",
            languageCode = "es-MX",
            localName = "Mole Negro con Pollo",
            aliases = listOf("mole negro", "mole"),
            englishName = "Oaxacan Black Mole with Chicken",
            pronunciation = "moh-leh neh-groh kohn poh-yoh",
            category = "Mains",
            typicalPrice = "$195 MXN",
            culturalExplanation = "The crown jewel of Oaxaca: a ceremonial sauce of 30+ roasted ingredients—chilhuacle chilies, charred tortilla, plantain, spices, nuts, and stone-ground Mexican chocolate—ladled over tender chicken.",
            referenceVisualDescription = "Velvety obsidian-brown glossy sauce blanketing braised chicken on a warm clay plate, dusted with toasted sesame seeds beside warm corn tortillas and red rice.",
            hiddenIngredients = listOf("Contains toasted peanuts, almonds, raisins, and sesame seeds", "May contain bread/cracker thickener (gluten) and lard"),
            allergenTags = listOf("CHICKEN", "MEAT", "PEANUTS", "TREE_NUTS", "GLUTEN"),
            spiceLevel = 2,
            orderPhraseLocal = "Me gustaría pedir un mole negro con pollo, por favor.",
            orderPhrasePhonetic = "Meh goo-stah-ree-ah peh-deer oon moh-leh neh-groh kohn poh-yoh."
        ),
        OfflineDishEntry(
            id = "es_tlayuda",
            country = "Mexico",
            languageName = "Spanish",
            languageCode = "es-MX",
            localName = "Tlayuda con Tasajo y Quesillo",
            aliases = listOf("tlayuda", "tasajo"),
            englishName = "Crispy Giant Oaxacan Corn Tortilla with Beef & Cheese",
            pronunciation = "tlah-yoo-dah kohn tah-sah-hoh",
            category = "Mains",
            typicalPrice = "$155 MXN",
            culturalExplanation = "A platter-sized artisanal corn tortilla toasted crisp over charcoal, spread with black bean paste, asiento (pork fat), stringy Oaxacan quesillo cheese, cabbage, and grilled thin beef.",
            referenceVisualDescription = "Huge toasted corn disk either open-faced or folded in half, oozing melted white cheese strands with charred beef strips, sliced avocado, and radish on the side.",
            hiddenIngredients = listOf("Traditional spread uses asiento (unrefined pork lard)", "Melted quesillo (dairy cheese)"),
            allergenTags = listOf("BEEF", "PORK", "MEAT", "DAIRY"),
            spiceLevel = 1,
            orderPhraseLocal = "Quiero una tlayuda con tasajo, por favor.",
            orderPhrasePhonetic = "Kee-eh-roh oo-nah tlah-yoo-dah kohn tah-sah-hoh, por fah-vor."
        ),
        OfflineDishEntry(
            id = "es_tacos_pastor",
            country = "Mexico",
            languageName = "Spanish",
            languageCode = "es-MX",
            localName = "Tacos al Pastor",
            aliases = listOf("al pastor", "tacos al pastor"),
            englishName = "Spit-Roasted Achiote Pork Tacos",
            pronunciation = "tah-kohs ahl pah-stor",
            category = "Mains",
            typicalPrice = "$85 MXN",
            culturalExplanation = "Inspired by Lebanese immigrants in Puebla: thin slices of achiote-and-guajillo marinated pork shaved straight off a rotating vertical spit (trompo) onto warm corn tortillas with a flick of sweet pineapple.",
            referenceVisualDescription = "Three small warm corn tortillas piled with crimson-charred shaved pork, diced white onion, fresh cilantro, and a tiny golden triangle of roasted pineapple.",
            hiddenIngredients = listOf("Marinated pork shoulder", "Pure corn tortillas are gluten-free, though check cross-contact"),
            allergenTags = listOf("PORK", "MEAT"),
            spiceLevel = 1,
            orderPhraseLocal = "Me da una orden de tacos al pastor con todo, por favor.",
            orderPhrasePhonetic = "Meh dah oo-nah or-den deh tah-kohs ahl pah-stor kohn toh-doh."
        ),
        OfflineDishEntry(
            id = "es_esquites",
            country = "Mexico",
            languageName = "Spanish",
            languageCode = "es-MX",
            localName = "Esquites con Epazote",
            aliases = listOf("esquites", "elote"),
            englishName = "Warm Herbed Street Corn Cup",
            pronunciation = "ehs-kee-tehs kohn eh-pah-soh-teh",
            category = "Starters",
            typicalPrice = "$55 MXN",
            culturalExplanation = "Tender white corn kernels simmered in aromatic epazote herb broth, served steaming in a cup with lime juice, crumbly cotija cheese, mayo, and piquín chili powder.",
            referenceVisualDescription = "Steaming cup of plump pale corn kernels swirled with creamy white mayo, snowy grated cheese, and a vibrant dusting of brick-red chili powder.",
            hiddenIngredients = listOf("Cotija cheese (dairy)", "Mayonnaise (egg)", "Occasionally simmered with chicken broth"),
            allergenTags = listOf("DAIRY", "EGGS"),
            spiceLevel = 1,
            orderPhraseLocal = "Unos esquites con poco chile, por favor.",
            orderPhrasePhonetic = "Oo-nohs ehs-kee-tehs kohn poh-koh chee-leh, por fah-vor."
        ),

        OfflineDishEntry(
            id = "es_horchata",
            country = "Mexico",
            languageName = "Spanish",
            languageCode = "es-MX",
            localName = "Agua de Horchata con Tuna",
            aliases = listOf("horchata", "agua de horchata"),
            englishName = "Oaxacan Cinnamon Rice Drink with Prickly Pear",
            pronunciation = "ah-gwah deh or-chah-tah kohn too-nah",
            category = "Drinks",
            typicalPrice = "$45 MXN",
            culturalExplanation = "Oaxaca's festive signature agua fresca: chilled sweet rice-and-cinnamon milk crowned with vibrant magenta prickly pear cactus syrup, diced melon, and crushed pecans.",
            referenceVisualDescription = "Tall frosted glass of creamy ivory cinnamon horchata marbled with ruby-pink cactus fruit juice and studded with crunchy nuts and cantaloupe cubes.",
            hiddenIngredients = listOf("Often sweetened with evaporated or condensed milk (dairy)", "Oaxacan style is topped with crushed pecans or almonds (tree nuts)"),
            allergenTags = listOf("DAIRY", "TREE_NUTS"),
            spiceLevel = 0,
            orderPhraseLocal = "Un vaso de agua de horchata con tuna, por favor.",
            orderPhrasePhonetic = "Oon vah-soh deh ah-gwah deh or-chah-tah kohn too-nah, por fah-vor."
        ),

        // FRANCE
        OfflineDishEntry(
            id = "fr_quenelle",
            country = "France",
            languageName = "French",
            languageCode = "fr-FR",
            localName = "Quenelle de Brochet Sauce Nantua",
            aliases = listOf("quenelle", "brochet", "nantua"),
            englishName = "Puffed Pike Soufflé Dumpling in Crayfish Sauce",
            pronunciation = "kuh-nel duh broh-shay sohs nahn-twah",
            category = "Mains",
            typicalPrice = "21€",
            culturalExplanation = "Lyon's beloved comfort dish: an airy, pillowy oval dumpling of whipped pike fish and choux pastry baked until golden and puffed, bathed in rich coral-pink crayfish cream sauce.",
            referenceVisualDescription = "Oval ceramic gratin dish bubbling with velvety rose-orange sauce over a cloud-like browned fish soufflé, traditionally served with steamed white rice.",
            hiddenIngredients = listOf("Freshwater pike fish & crayfish butter (shellfish)", "Heavy cream, butter, eggs, and wheat flour panade"),
            allergenTags = listOf("FISH", "SHELLFISH", "DAIRY", "EGGS", "GLUTEN"),
            spiceLevel = 0,
            orderPhraseLocal = "Je voudrais la quenelle de brochet, s'il vous plaît.",
            orderPhrasePhonetic = "Zhuh voo-dreh lah kuh-nel duh broh-shay, seel voo pleh."
        ),
        OfflineDishEntry(
            id = "fr_bourguignon",
            country = "France",
            languageName = "French",
            languageCode = "fr-FR",
            localName = "Boeuf Bourguignon",
            aliases = listOf("boeuf bourguignon", "bœuf bourguignon", "bourguignon"),
            englishName = "Burgundy Red Wine Braised Beef",
            pronunciation = "buhf boor-gee-nyohn",
            category = "Mains",
            typicalPrice = "24€",
            culturalExplanation = "Slow-braised beef chuck stewed for hours in Pinot Noir red wine with pearl onions, smoked pork lardons, and sautéed mushrooms until fork-tender.",
            referenceVisualDescription = "Deep mahogany glossy stew served in a warm cast-iron cocotte with glazed carrots, pearl onions, and buttery mashed potatoes or tagliatelle.",
            hiddenIngredients = listOf("Simmered in red wine (alcohol)", "Smoked pork bacon lardons", "Butter & wheat flour roux"),
            allergenTags = listOf("BEEF", "PORK", "MEAT", "ALCOHOL", "DAIRY", "GLUTEN"),
            spiceLevel = 0,
            orderPhraseLocal = "Je vais prendre le boeuf bourguignon, s'il vous plaît.",
            orderPhrasePhonetic = "Zhuh veh prahn-druh luh buhf boor-gee-nyohn, seel voo pleh."
        ),
        OfflineDishEntry(
            id = "fr_salade_lyonnaise",
            country = "France",
            languageName = "French",
            languageCode = "fr-FR",
            localName = "Salade Lyonnaise",
            aliases = listOf("salade lyonnaise", "lyonnaise"),
            englishName = "Frisée Salad with Warm Lardons & Poached Egg",
            pronunciation = "sah-lahd lee-oh-nehz",
            category = "Starters",
            typicalPrice = "14€",
            culturalExplanation = "A classic Lyon bistro starter where crisp curly frisée lettuce is tossed in warm Dijon mustard vinaigrette with sizzling smoked bacon lardons, garlic croutons, and a runny poached egg that doubles as a rich dressing.",
            referenceVisualDescription = "Generous mound of pale-green frisée topped with golden toasted bread cubes, glossy browned bacon bits, and a trembling poached egg ready to break.",
            hiddenIngredients = listOf("Smoked pork bacon lardons", "Poached egg", "Wheat bread croutons & Dijon mustard vinaigrette"),
            allergenTags = listOf("PORK", "MEAT", "EGGS", "GLUTEN"),
            spiceLevel = 0,
            orderPhraseLocal = "Je voudrais une salade lyonnaise en entrée, s'il vous plaît.",
            orderPhrasePhonetic = "Zhuh voo-dreh oon sah-lahd lee-oh-nehz ahn ahn-tray, seel voo pleh."
        ),
        OfflineDishEntry(
            id = "fr_ratatouille",
            country = "France",
            languageName = "French",
            languageCode = "fr-FR",
            localName = "Ratatouille Provençale",
            aliases = listOf("ratatouille"),
            englishName = "Provençal Slow-Stewed Summer Vegetables",
            pronunciation = "rah-tah-too-yuh",
            category = "Mains",
            typicalPrice = "16€",
            culturalExplanation = "Sun-ripened eggplant, zucchini, bell peppers, and tomatoes gently stewed in olive oil with thyme, garlic, and basil. Naturally plant-based and deeply fragrant.",
            referenceVisualDescription = "Rustic bowl of jewel-toned tender vegetables gleaming with golden olive oil and fresh basil leaves.",
            hiddenIngredients = listOf("Olive oil & herbs (verify kitchen doesn't finish with butter)"),
            allergenTags = emptyList(),
            spiceLevel = 0,
            orderPhraseLocal = "Une ratatouille provençale, s'il vous plaît.",
            orderPhrasePhonetic = "Oon rah-tah-too-yuh proh-vahn-sahl, seel voo pleh."
        ),

        OfflineDishEntry(
            id = "fr_creme_brulee",
            country = "France",
            languageName = "French",
            languageCode = "fr-FR",
            localName = "Crème Brûlée à la Vanille",
            aliases = listOf("crème brûlée", "creme brulee"),
            englishName = "Caramelized Vanilla Bean Custard",
            pronunciation = "krem broo-lay ah lah vah-nee",
            category = "Desserts",
            typicalPrice = "9€",
            culturalExplanation = "Velvety chilled custard infused with Madagascar vanilla beans, sealed beneath a crackling glass-thin crust of torched amber caramel. Tap firmly with the back of your spoon to shatter the top.",
            referenceVisualDescription = "Shallow porcelain ramekin with a gleaming amber-gold burnt sugar lid speckled with dark vanilla seeds underneath.",
            hiddenIngredients = listOf("Heavy cream (dairy)", "Rich egg yolk custard base (naturally gluten-free)"),
            allergenTags = listOf("DAIRY", "EGGS"),
            spiceLevel = 0,
            orderPhraseLocal = "Une crème brûlée à la vanille pour le dessert, s'il vous plaît.",
            orderPhrasePhonetic = "Oon krem broo-lay ah lah vah-nee poor luh deh-sehr, seel voo pleh."
        ),

        // ITALY
        OfflineDishEntry(
            id = "it_carbonara",
            country = "Italy",
            languageName = "Italian",
            languageCode = "it-IT",
            localName = "Spaghetti alla Carbonara",
            aliases = listOf("carbonara", "spaghetti alla carbonara"),
            englishName = "Roman Egg, Pecorino & Cured Pork Cheek Pasta",
            pronunciation = "spah-get-tee ah-lah kar-boh-nah-rah",
            category = "Mains",
            typicalPrice = "15€",
            culturalExplanation = "Authentic Roman carbonara uses zero heavy cream: its glossy golden sauce is an emulsion of egg yolks, sharp Pecorino Romano sheep cheese, cracked black pepper, and crisp guanciale.",
            referenceVisualDescription = "Al dente spaghetti coated in silky golden-yellow sauce studded with crisp golden-brown cured pork cheek cubes and coarse black pepper.",
            hiddenIngredients = listOf("Guanciale (cured pork jowl)", "Egg yolks", "Pecorino cheese (dairy)", "Durum wheat pasta"),
            allergenTags = listOf("PORK", "MEAT", "EGGS", "DAIRY", "GLUTEN"),
            spiceLevel = 0,
            orderPhraseLocal = "Vorrei degli spaghetti alla carbonara, per favore.",
            orderPhrasePhonetic = "Vor-ray deh-lyee spah-get-tee ah-lah kar-boh-nah-rah."
        ),

        OfflineDishEntry(
            id = "it_tiramisu",
            country = "Italy",
            languageName = "Italian",
            languageCode = "it-IT",
            localName = "Tiramisù della Casa",
            aliases = listOf("tiramisu", "tiramisù"),
            englishName = "Espresso-Soaked Mascarpone Layer Dessert",
            pronunciation = "tee-rah-mee-soo",
            category = "Desserts",
            typicalPrice = "8€",
            culturalExplanation = "Literally 'pick me up': airy savoiardi sponge biscuits soaked in bold Italian espresso and layered with whipped mascarpone cream, dusted generously with unsweetened bitter cocoa.",
            referenceVisualDescription = "Plump square slice showing alternating pale-ivory cream clouds and dark coffee-soaked sponge layers under a velvety cocoa blanket.",
            hiddenIngredients = listOf("Mascarpone cream (dairy)", "Raw whipped egg yolks & wheat ladyfingers", "Traditional recipes often include Marsala wine or coffee liqueur (alcohol)"),
            allergenTags = listOf("DAIRY", "EGGS", "GLUTEN", "ALCOHOL"),
            spiceLevel = 0,
            orderPhraseLocal = "Vorrei un tiramisù della casa, per favore.",
            orderPhrasePhonetic = "Vor-ray oon tee-rah-mee-soo del-lah kah-zah, pehr fah-voh-reh."
        ),

        // THAILAND
        OfflineDishEntry(
            id = "th_pad_kra_pao",
            country = "Thailand",
            languageName = "Thai",
            languageCode = "th-TH",
            localName = "ผัดกะเพราหมูสับไข่ดาว",
            aliases = listOf("pad kra pao", "kaprao", "ผัดกะเพรา"),
            englishName = "Holy Basil Chili Stir-Fry with Crispy Fried Egg",
            pronunciation = "paht grah-pow moo sahp kai dow",
            category = "Mains",
            typicalPrice = "80฿",
            culturalExplanation = "Thailand's ultimate everyday comfort plate: minced meat flash-fried in a scorching wok with garlic, bird's-eye chilies, fish sauce, and peppery holy basil, crowned with a lace-edged fried egg over jasmine rice.",
            referenceVisualDescription = "Steamed jasmine rice alongside aromatic dark-glazed minced pork flecked with red chilies and green basil leaves, topped with a runny-yolk crispy fried egg.",
            hiddenIngredients = listOf("Oyster sauce (shellfish) & fish sauce", "Pork (can request chicken 'gai' or tofu)", "Soy sauce (wheat)"),
            allergenTags = listOf("PORK", "MEAT", "SHELLFISH", "FISH", "EGGS", "SOY", "GLUTEN"),
            spiceLevel = 3,
            orderPhraseLocal = "ขอผัดกะเพราไข่ดาวหนึ่งจาน เผ็ดน้อยครับ/ค่ะ",
            orderPhrasePhonetic = "Kaw paht grah-pow kai dow neung jahn, pet noy krap/kah."
        ),

        OfflineDishEntry(
            id = "th_pad_thai",
            country = "Thailand",
            languageName = "Thai",
            languageCode = "th-TH",
            localName = "ผัดไทยกุ้งสด",
            aliases = listOf("pad thai", "ผัดไทย"),
            englishName = "Tamarind Stir-Fried Rice Noodles with Prawns",
            pronunciation = "paht tai goong soht",
            category = "Mains",
            typicalPrice = "110฿",
            culturalExplanation = "Chewy thin rice noodles wok-tossed in sweet-tart tamarind glaze with fresh prawns, firm tofu cubes, pickled radish, and egg. Squeeze fresh lime and mix in crushed roasted peanuts from the side of the plate.",
            referenceVisualDescription = "Tangled amber-glossy rice noodles studded with pink shrimp and garlic chives, flanked by raw bean sprouts, a lime wedge, and a pile of crushed peanuts.",
            hiddenIngredients = listOf("Crushed roasted peanuts", "Dried shrimp & fish sauce in tamarind glaze", "Scrambled egg & tofu (soy); rice noodles are naturally gluten-free"),
            allergenTags = listOf("SHELLFISH", "FISH", "PEANUTS", "EGGS", "SOY"),
            spiceLevel = 1,
            orderPhraseLocal = "ขอผัดไทยกุ้งสดหนึ่งจานครับ/ค่ะ",
            orderPhrasePhonetic = "Kaw paht tai goong soht neung jahn krap/kah."
        ),

        // KOREA
        OfflineDishEntry(
            id = "ko_bibimbap",
            country = "Korea",
            languageName = "Korean",
            languageCode = "ko-KR",
            localName = "돌솥비빔밥",
            aliases = listOf("bibimbap", "dolsot", "돌솥비빔밥", "비빔밥"),
            englishName = "Sizzling Stone-Pot Mixed Rice Bowl",
            pronunciation = "dohl-soht bee-beem-bahp",
            category = "Mains",
            typicalPrice = "₩11,000",
            culturalExplanation = "Warm rice served in a blazing hot stone bowl that crisps the bottom rice into crunchy golden nurungji, arranged with colorful seasoned vegetables, egg, and gochujang chili paste. Stir everything vigorously with your spoon before eating!",
            referenceVisualDescription = "Black sizzling stone pot arranged like a color wheel of spinach, fernbrake, julienned carrots, bean sprouts, beef, and a sunny egg yolk.",
            hiddenIngredients = listOf("Gochujang paste often contains wheat/barley & soy", "Sesame oil & seeds", "Check if beef is included"),
            allergenTags = listOf("BEEF", "MEAT", "EGGS", "SOY", "GLUTEN"),
            spiceLevel = 2,
            orderPhraseLocal = "돌솥비빔밥 하나 주세요.",
            orderPhrasePhonetic = "Dohl-soht bee-beem-bahp hah-nah joo-seh-yoh."
        ),
        OfflineDishEntry(
            id = "ko_kimchi_jjigae",
            country = "Korea",
            languageName = "Korean",
            languageCode = "ko-KR",
            localName = "돼지고기 김치찌개",
            aliases = listOf("kimchi jjigae", "김치찌개"),
            englishName = "Bubbling Aged Kimchi & Pork Stew",
            pronunciation = "keem-chee jee-geh",
            category = "Mains",
            typicalPrice = "₩10,000",
            culturalExplanation = "Korea's beloved comforting stew simmered with tangy well-fermented napa cabbage kimchi, savory pork belly, silken tofu, and scallions in a crimson chili broth. Served roaring hot with a bowl of steamed rice.",
            referenceVisualDescription = "Black earthenware pot bubbling vigorously with ruby-red broth, tender slices of pork, white tofu blocks, and green onion rings.",
            hiddenIngredients = listOf("Traditional kimchi is fermented with salted shrimp (saeujeot) and anchovy fish sauce", "Pork belly & silken tofu (soy)"),
            allergenTags = listOf("PORK", "MEAT", "SHELLFISH", "FISH", "SOY"),
            spiceLevel = 2,
            orderPhraseLocal = "김치찌개 하나 주세요.",
            orderPhrasePhonetic = "Keem-chee jee-geh hah-nah joo-seh-yoh."
        )
    )

    fun toDishItem(entry: OfflineDishEntry, menuId: String = "offline_guide"): DishItem = DishItem(
        id = "${menuId}_${entry.id}",
        menuId = menuId,
        localName = entry.localName,
        englishName = entry.englishName,
        pronunciation = entry.pronunciation,
        category = entry.category,
        price = entry.typicalPrice,
        culturalExplanation = entry.culturalExplanation,
        referenceVisualDescription = entry.referenceVisualDescription,
        hiddenIngredients = entry.hiddenIngredients,
        allergenTags = entry.allergenTags,
        spiceLevel = entry.spiceLevel,
        orderPhraseLocal = entry.orderPhraseLocal,
        orderPhrasePhonetic = entry.orderPhrasePhonetic,
        isDeepHydrated = true
    )

    /**
     * Tier-4 Offline Fallback Analyzer:
     * Decodes raw text or preset menus using the bundled local dish knowledge base +
     * multilingual allergen keyword matcher so travelers NEVER get stuck at a dinner table.
     */
    fun analyzeOfflineMenu(
        rawText: String,
        titleHint: String,
        languageCodeHint: String?,
        fallbackReason: String,
        sourceImageUri: String? = null,
        sampleDrawableName: String? = null,
        contentHash: String = "",
        customAllergens: Set<String> = emptySet()
    ): ScannedMenu {
        val menuId = "menu_${UUID.randomUUID().toString().take(8)}"
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.length >= 2 && !it.startsWith("(") }

        val detectedLangCode = languageCodeHint ?: detectLanguageCode(rawText)
        val detectedLangName = languageNameFor(detectedLangCode)

        val matchedDishes = mutableListOf<DishItem>()
        val usedEntryIds = mutableSetOf<String>()

        for (line in lines) {
            // Skip pure section headers
            if (isSectionHeader(line)) continue

            val extractedPrice = extractPrice(line)
            val cleanedName = stripPrice(line)
            if (cleanedName.length < 2) continue

            val catalogMatch = findCatalogMatch(cleanedName)
            if (catalogMatch != null && usedEntryIds.add(catalogMatch.id)) {
                matchedDishes.add(
                    toDishItem(catalogMatch, menuId).copy(
                        price = extractedPrice.ifBlank { catalogMatch.typicalPrice }
                    )
                )
            } else {
                // On-device Stage-1 heuristic allergen & translation decoder for unseen lines
                val inferredAllergens = inferAllergensFromKeywords(cleanedName)
                val customMatches = customAllergens
                    .map { it.trim() }
                    .filter { it.length >= 2 && cleanedName.contains(it, ignoreCase = true) }
                val hiddenNotes = buildList {
                    if (inferredAllergens.isNotEmpty()) {
                        add("Keyword match flagged: ${inferredAllergens.joinToString(", ")}")
                    }
                    if (customMatches.isNotEmpty()) {
                        add("Custom allergen watchlist match: ${customMatches.joinToString(", ")}")
                    }
                    if (isEmpty()) {
                        add("Verify hidden sauces or broths with your server using the Waiter Card.")
                    }
                }
                matchedDishes.add(
                    DishItem(
                        id = "${menuId}_line_${matchedDishes.size}",
                        menuId = menuId,
                        localName = cleanedName,
                        englishName = "Local Menu Item (Offline Mode)",
                        pronunciation = cleanedName,
                        category = "Mains",
                        price = extractedPrice,
                        culturalExplanation = "Decoded locally without cloud AI quota. Tap 'Retry Deep AI' below once signal or quota returns for full cultural notes and cooking history.",
                        referenceVisualDescription = "Visual plating description will hydrate when Deep Cultural AI is available.",
                        hiddenIngredients = hiddenNotes,
                        allergenTags = inferredAllergens,
                        spiceLevel = if (containsSpicyKeyword(cleanedName)) 2 else 0,
                        orderPhraseLocal = cleanedName,
                        orderPhrasePhonetic = cleanedName,
                        isDeepHydrated = false
                    )
                )
            }
        }

        // If rawText was empty (e.g., offline camera snap without text), provide country-relevant starter cards
        val finalDishes = if (matchedDishes.isEmpty()) {
            entries.filter { it.languageCode == detectedLangCode }
                .ifEmpty { entries.take(6) }
                .map { toDishItem(it, menuId) }
        } else {
            matchedDishes
        }

        return ScannedMenu(
            id = menuId,
            restaurantTitle = titleHint.ifBlank { "$detectedLangName Offline Menu" },
            detectedLanguage = detectedLangName,
            languageCode = detectedLangCode,
            cuisineType = "$detectedLangName Local Dining",
            diningEtiquetteTip = etiquetteTipFor(detectedLangCode),
            engineUsed = AnalysisEngine.OFFLINE_CULTURAL_FALLBACK,
            fallbackReason = fallbackReason,
            dishes = finalDishes,
            sourceImageUri = sourceImageUri,
            sampleDrawableName = sampleDrawableName,
            contentHash = contentHash
        ).withResolvedMetadata(rawText)
    }

    private fun findCatalogMatch(text: String): OfflineDishEntry? {
        val lower = text.lowercase()
        return entries.firstOrNull { entry ->
            lower.contains(entry.localName.lowercase()) ||
                entry.aliases.any { alias -> lower.contains(alias.lowercase()) }
        }
    }

    private fun isSectionHeader(line: String): Boolean {
        val lower = line.lowercase()
        return lower.startsWith("お食事") ||
            lower.startsWith("おつまみ") ||
            lower.startsWith("甘味") ||
            lower in setOf("starters", "mains", "desserts", "drinks", "menu", "entrées", "plats")
    }

    private val PRICE_PATTERN = Regex(
        "([¥$€£฿₩]\\s?[0-9.,]+(?:\\s?(?:MXN|VND|USD|EUR|JPY))?|[0-9.,]+\\s?(?:円|đ|€|฿|MXN|VND|USD))"
    )

    private fun extractPrice(line: String): String {
        return PRICE_PATTERN.find(line)?.value?.trim().orEmpty()
    }

    private fun stripPrice(line: String): String {
        return line
            .replace(PRICE_PATTERN, "")
            .replace(Regex("\\s*[-–—]+\\s*$"), "")
            .trim()
    }

    private fun detectLanguageCode(text: String): String {
        if (text.isBlank()) return "ja-JP"
        return when {
            text.any { it in '\u3040'..'\u30FF' || it in '\u4E00'..'\u9FFF' } -> "ja-JP"
            text.any { it in '\uAC00'..'\uD7AF' } -> "ko-KR"
            text.any { it in '\u0E00'..'\u0E7F' } -> "th-TH"
            Regex("[ăâđêôơưĂÂĐÊÔƠƯ]").containsMatchIn(text) -> "vi-VN"
            Regex("\\b(pollo|tacos|quesillo|salsa|chile|mxn)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "es-MX"
            Regex("\\b(boeuf|poulet|crème|salade|sauce|quenelle)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "fr-FR"
            Regex("\\b(spaghetti|pasta|risotto|gnocchi|carbonara)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "it-IT"
            else -> "en-US"
        }
    }

    private fun languageNameFor(code: String): String = when (code.substringBefore("-").lowercase()) {
        "ja" -> "Japanese"
        "vi" -> "Vietnamese"
        "es" -> "Spanish"
        "fr" -> "French"
        "it" -> "Italian"
        "th" -> "Thai"
        "ko" -> "Korean"
        else -> "Local"
    }

    private fun etiquetteTipFor(code: String): String = when (code.substringBefore("-").lowercase()) {
        "ja" -> "Say 'Sumimasen' to catch your server's attention. Tipping is not customary in Japan; pay at the front register."
        "vi" -> "Fresh herbs and lime on the table are meant to be torn and added directly into your bowl. Small bills make street-food payment smooth."
        "es" -> "Say 'Buen provecho' when greeting diners at nearby tables. Ask '¿Pica mucho?' to check salsa heat before pouring."
        "fr" -> "Always greet with 'Bonjour' or 'Bonsoir' first. Service is included ('service compris'), and bread goes directly on the table."
        "it" -> "Ordering 'coperto' is a standard table cover charge. Avoid asking for Parmesan on seafood pasta."
        "th" -> "Use the fork to push food onto your spoon—the spoon goes into your mouth, not the fork. Dishes are shared family-style."
        "ko" -> "Side dishes (banchan) are complimentary and refillable. Look for a small call bell button on the edge of the table."
        else -> "Show the full-screen Waiter Card if the dining room is lively or loud."
    }

    private fun matchesAnyWord(lower: String, latinWords: List<String>, nonLatinSubstrings: List<String> = emptyList()): Boolean {
        if (nonLatinSubstrings.any { it in lower }) return true
        return latinWords.any { word ->
            Regex("(?<![\\p{L}])${Regex.escape(word)}(?![\\p{L}])").containsMatchIn(lower)
        }
    }

    private fun inferAllergensFromKeywords(text: String): List<String> {
        val lower = text.lowercase()
        val tags = mutableSetOf<String>()
        if (matchesAnyWord(
                lower,
                latinWords = listOf("pork", "cerdo", "porc", "thịt heo", "heo", "bacon", "bún chả", "lardon", "lardons", "guanciale", "chashu"),
                nonLatinSubstrings = listOf("豚", "หมู")
            )
        ) tags.add("PORK")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("tôm", "shrimp", "prawn", "camarón", "crevette", "crayfish", "octopus", "crab", "mussel", "lobster"),
                nonLatinSubstrings = listOf("海老", "えび", "たこ")
            )
        ) tags.add("SHELLFISH")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("cá", "fish", "pescado", "poisson", "brochet", "salmon", "tuna", "dashi", "anchovy"),
                nonLatinSubstrings = listOf("魚")
            )
        ) tags.add("FISH")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("peanut", "peanuts", "đậu phộng", "cacahuate", "mole", "almond", "almonds", "cashew", "walnut", "hazelnut"),
                nonLatinSubstrings = listOf("ถั่ว")
            )
        ) tags.add("PEANUTS")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("queso", "quesillo", "crème", "cream", "cheese", "milk", "butter", "ice cream", "gelato", "crema", "parfait"),
                nonLatinSubstrings = listOf("アイス", "パフェ")
            )
        ) tags.add("DAIRY")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("trứng", "egg", "eggs", "huevo", "oeuf", "œuf"),
                nonLatinSubstrings = listOf("卵", "玉子", "ไข่")
            )
        ) tags.add("EGGS")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("pasta", "spaghetti", "bread", "ramen", "udon", "wheat", "flour", "noodle", "noodles", "tempura"),
                nonLatinSubstrings = listOf("ラーメン", "うどん", "天ぷら")
            )
        ) tags.add("GLUTEN")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("tofu", "soy", "soya", "edamame", "kinako"),
                nonLatinSubstrings = listOf("豆腐", "豆", "きな粉")
            )
        ) tags.add("SOY")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("wine", "vin", "bourguignon", "sake", "mirin", "beer", "rum", "brandy"),
                nonLatinSubstrings = listOf("酒")
            )
        ) tags.add("ALCOHOL")
        return tags.toList()
    }

    private fun containsSpicyKeyword(text: String): Boolean {
        val lower = text.lowercase()
        return matchesAnyWord(
            lower,
            latinWords = listOf("chile", "spicy", "chili", "sichuan", "habanero", "jalapeño", "cay"),
            nonLatinSubstrings = listOf("辣", "辛", "김치", "กะเพรา")
        )
    }
}
