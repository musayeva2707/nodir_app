package uz.nodir.app.data

import uz.nodir.app.ai.BandWidth
import uz.nodir.app.ai.DesignStyle
import uz.nodir.app.ai.ItemType
import uz.nodir.app.ai.Metal
import uz.nodir.app.ai.OfflineParams
import uz.nodir.app.ai.StoneColor

data class Master(
    val id: String,
    val name: String,
    val city: String,
    val district: String,
    val bio: String,
    val years: Int,
    val rating: Double,
    val reviews: Int,
    val completedOrders: Int,
    val onTimeRate: Double,
    val replyHours: Double,
    val verified: Boolean = true,
    val paused: Boolean = false,
    val makesCustom: Boolean = true,
    val itemTypes: Set<ItemType>,
    val setsStones: Boolean = true,
    val engraves: Boolean = true,
    val capacity: Int,
    val activeOrders: Int,
    val leadDays: Map<ItemType, Int>,
    val deliveryDays: Int,
    val styleTags: List<String>,
    val promoted: Boolean = false,
    val badges: List<String> = emptyList(),
    val priceTable: PriceTable,
    val portfolio: List<Pair<OfflineParams, DesignStyle>>,
    val initials: String = name.split(" ").take(2).joinToString("") { it.take(1) },
)

data class Piece(
    val id: String,
    val title: String,
    val masterId: String,
    val price: Long,
    val salePrice: Long? = null,
    val weightG: Double,
    val fineness: String,
    val stones: String,
    val params: OfflineParams,
    val style: DesignStyle,
    val sizes: List<String>,
    val daysToShip: Int,
    val rating: Double,
    val reviews: Int,
    val isNew: Boolean = false,
)

enum class OrderStatusKind { InProgress, ActionNeeded, Done, Problem, Cancelled }

data class OrderStep(val title: String, val date: String?, val done: Boolean, val photos: Int = 0, val note: String = "")

data class Order(
    val id: String,
    val number: String,
    val title: String,
    val masterId: String,
    val customerName: String,
    val custom: Boolean,
    val status: String,
    val statusKind: OrderStatusKind,
    val nextStep: String,
    val dueDate: String,
    val late: Boolean = false,
    val total: Long,
    val paid: Long,
    val params: OfflineParams,
    val style: DesignStyle,
    val steps: List<OrderStep>,
) {
    val progress: Float get() = steps.count { it.done }.toFloat() / steps.size.coerceAtLeast(1)
}

data class Friend(val id: String, val name: String, val birthday: String?, val daysToBirthday: Int?, val sizeSaved: Boolean, val wishlist: Int)

data class QuoteRequest(
    val id: String,
    val customer: String,
    val city: String,
    val title: String,
    val budget: String,
    val neededBy: String,
    val estimate: String,
    val hoursLeft: Int,
    val params: OfflineParams,
    val style: DesignStyle,
)

object SampleData {

    private fun table(gold585: Long, gold750: Long, silver: Long?, labourScale: Double, minOrder: Long, supplyScale: Double = 1.0) = PriceTable(
        metalPricePerGram = buildMap {
            put("${Metal.YellowGold.id}:585", gold585); put("${Metal.WhiteGold.id}:585", gold585 + 40_000); put("${Metal.RoseGold.id}:585", gold585 + 10_000)
            put("${Metal.YellowGold.id}:750", gold750); put("${Metal.WhiteGold.id}:750", gold750 + 50_000); put("${Metal.RoseGold.id}:750", gold750 + 15_000)
            if (silver != null) put("${Metal.Silver.id}:925", silver)
        },
        baseLabour = mapOf(
            ItemType.Ring to 350_000, ItemType.Earrings to 450_000, ItemType.Pendant to 300_000, ItemType.Bracelet to 600_000,
            ItemType.Necklace to 550_000, ItemType.Chain to 400_000, ItemType.Brooch to 480_000, ItemType.Set to 950_000,
        ).mapValues { (it.value * labourScale).toLong() },
        stoneSettingSmall = 25_000, stoneSettingMedium = 60_000, stoneSettingLarge = 120_000,
        stoneSupplySmall = (45_000 * supplyScale).toLong(), stoneSupplyMedium = (280_000 * supplyScale).toLong(), stoneSupplyLarge = (1_200_000 * supplyScale).toLong(),
        engraving = 80_000, rushPct = 20, minOrder = minOrder,
    )

    private val allTypes = ItemType.entries.toSet()
    private fun lead(base: Int) = ItemType.entries.associateWith { t ->
        base + when (t) { ItemType.Ring, ItemType.Pendant -> 0; ItemType.Earrings, ItemType.Chain -> 2; else -> 4 }
    }

    private fun p(type: ItemType, variant: Int, metal: Metal, stone: StoneColor = StoneColor.Diamond, stones: Boolean = true, band: BandWidth = BandWidth.Medium, ornament: Boolean = false, minimal: Boolean = false, accent: Boolean = false) =
        OfflineParams(type, variant, band, ornament, accent, minimal) to DesignStyle(metal, stone, stones)

    val masters: List<Master> = listOf(
        Master(
            id = "m1", name = "Dilnoza's Workshop", city = "Tashkent", district = "Yunusobod",
            bio = "Engagement rings and fine stone setting. Every piece hand-finished and hallmarked.",
            years = 12, rating = 4.9, reviews = 126, completedOrders = 340, onTimeRate = 0.97, replyHours = 1.5,
            itemTypes = allTypes, capacity = 12, activeOrders = 7, leadDays = lead(9), deliveryDays = 1,
            styleTags = listOf("classic", "solitaire", "halo", "minimal"), promoted = true, badges = listOf("Top rated", "Replies fast"),
            priceTable = table(720_000, 930_000, 19_000, 1.1, 600_000),
            portfolio = listOf(p(ItemType.Ring, 0, Metal.WhiteGold), p(ItemType.Ring, 1, Metal.YellowGold), p(ItemType.Earrings, 1, Metal.WhiteGold)),
        ),
        Master(
            id = "m2", name = "Registan Jewels", city = "Samarkand", district = "Registan",
            bio = "Third-generation jewelers. Uzbek ornament, filigree and enamel in gold.",
            years = 25, rating = 4.8, reviews = 212, completedOrders = 610, onTimeRate = 0.93, replyHours = 3.0,
            itemTypes = allTypes, capacity = 15, activeOrders = 11, leadDays = lead(12), deliveryDays = 2,
            styleTags = listOf("uzbek ornament", "ornate", "medallion", "signet", "filigree"), badges = listOf("Top rated"),
            priceTable = table(700_000, 905_000, 18_000, 1.25, 700_000),
            portfolio = listOf(p(ItemType.Pendant, 2, Metal.YellowGold, StoneColor.Ruby, ornament = true), p(ItemType.Ring, 5, Metal.YellowGold, ornament = true), p(ItemType.Bracelet, 2, Metal.YellowGold, StoneColor.Emerald, ornament = true)),
        ),
        Master(
            id = "m3", name = "Oltin Usta", city = "Tashkent", district = "Chilonzor",
            bio = "Everyday gold at fair prices. Fast casting from 3D models.",
            years = 8, rating = 4.7, reviews = 58, completedOrders = 190, onTimeRate = 0.95, replyHours = 0.8,
            itemTypes = setOf(ItemType.Ring, ItemType.Earrings, ItemType.Pendant, ItemType.Chain, ItemType.Bracelet, ItemType.Necklace),
            capacity = 20, activeOrders = 6, leadDays = lead(6), deliveryDays = 1,
            styleTags = listOf("minimal", "bold", "chain", "studs"), badges = listOf("Replies fast"),
            priceTable = table(690_000, 880_000, 17_000, 0.85, 450_000),
            portfolio = listOf(p(ItemType.Ring, 3, Metal.YellowGold, minimal = true), p(ItemType.Chain, 1, Metal.YellowGold, stones = false), p(ItemType.Earrings, 2, Metal.RoseGold)),
        ),
        Master(
            id = "m4", name = "Kumush Atelier", city = "Tashkent", district = "Mirzo Ulug'bek",
            bio = "Silver specialists: 925 silver and gold-plated silver, modern shapes.",
            years = 6, rating = 4.6, reviews = 41, completedOrders = 120, onTimeRate = 0.91, replyHours = 2.0,
            itemTypes = setOf(ItemType.Ring, ItemType.Earrings, ItemType.Pendant, ItemType.Bracelet, ItemType.Necklace, ItemType.Brooch, ItemType.Set),
            capacity = 10, activeOrders = 4, leadDays = lead(7), deliveryDays = 1,
            styleTags = listOf("minimal", "modern", "crescent", "heart"),
            priceTable = table(760_000, 980_000, 16_000, 0.75, 250_000, supplyScale = 0.6),
            portfolio = listOf(p(ItemType.Pendant, 3, Metal.Silver, StoneColor.Topaz), p(ItemType.Bracelet, 3, Metal.Silver, StoneColor.Pink), p(ItemType.Ring, 4, Metal.Silver, StoneColor.Amethyst)),
        ),
        Master(
            id = "m5", name = "Bukhara Filigree House", city = "Bukhara", district = "Old City",
            bio = "Hand filigree and engraving, traditional Bukhara patterns.",
            years = 30, rating = 5.0, reviews = 3, completedOrders = 22, onTimeRate = 1.0, replyHours = 6.0,
            itemTypes = setOf(ItemType.Ring, ItemType.Earrings, ItemType.Pendant, ItemType.Bracelet, ItemType.Brooch),
            capacity = 6, activeOrders = 2, leadDays = lead(14), deliveryDays = 3,
            styleTags = listOf("uzbek ornament", "filigree", "ornate", "chandelier"),
            priceTable = table(710_000, 920_000, 18_500, 1.4, 800_000),
            portfolio = listOf(p(ItemType.Earrings, 3, Metal.YellowGold, StoneColor.Ruby, ornament = true), p(ItemType.Brooch, 0, Metal.YellowGold, StoneColor.Sapphire)),
        ),
        Master(
            id = "m6", name = "Nodira Gold Studio", city = "Tashkent", district = "Shayxontohur",
            bio = "Bridal sets and coloured stones. Certificates for every natural stone.",
            years = 10, rating = 4.8, reviews = 87, completedOrders = 260, onTimeRate = 0.9, replyHours = 2.5,
            itemTypes = allTypes, capacity = 10, activeOrders = 8, leadDays = lead(10), deliveryDays = 1,
            styleTags = listOf("set", "three-stone", "halo", "classic", "teardrop"), promoted = true,
            priceTable = table(735_000, 950_000, null, 1.15, 900_000),
            portfolio = listOf(p(ItemType.Set, 0, Metal.RoseGold, StoneColor.Pink), p(ItemType.Ring, 2, Metal.WhiteGold, StoneColor.Sapphire), p(ItemType.Pendant, 0, Metal.WhiteGold, StoneColor.Emerald)),
        ),
        Master(
            id = "m7", name = "Fergana Craft", city = "Fergana", district = "Markaz",
            bio = "Rings and bracelets, strong on casting and polishing.",
            years = 4, rating = 4.4, reviews = 19, completedOrders = 48, onTimeRate = 0.86, replyHours = 5.0,
            itemTypes = setOf(ItemType.Ring, ItemType.Bracelet, ItemType.Chain),
            setsStones = false, capacity = 8, activeOrders = 7, leadDays = lead(8), deliveryDays = 3,
            styleTags = listOf("bold", "bangle", "cuff"),
            priceTable = table(680_000, 870_000, 16_500, 0.8, 400_000),
            portfolio = listOf(p(ItemType.Bracelet, 1, Metal.YellowGold, stones = false, ornament = true), p(ItemType.Ring, 5, Metal.RoseGold, stones = false)),
        ),
    )

    fun master(id: String) = masters.first { it.id == id }

    val pieces: List<Piece> = listOf(
        Piece("p1", "Solitaire ring, 0.5 ct", "m1", 6_850_000, null, 2.4, "585", "1 lab-grown diamond, 5 mm", p(ItemType.Ring, 0, Metal.WhiteGold).first, p(ItemType.Ring, 0, Metal.WhiteGold).second, listOf("15", "16", "16.5", "17", "17.5", "18"), 2, 4.9, 34, isNew = true),
        Piece("p2", "Samarkand medallion", "m2", 4_200_000, 3_790_000, 3.1, "585", "1 ruby, 3 mm", p(ItemType.Pendant, 2, Metal.YellowGold, StoneColor.Ruby, ornament = true).first, p(ItemType.Pendant, 2, Metal.YellowGold, StoneColor.Ruby).second, listOf("45 cm", "50 cm"), 3, 4.8, 21),
        Piece("p3", "Rose gold hoops", "m3", 2_950_000, null, 2.8, "585", "10 cubic zirconia, 1.5 mm", p(ItemType.Earrings, 2, Metal.RoseGold).first, p(ItemType.Earrings, 2, Metal.RoseGold).second, listOf("One size"), 1, 4.7, 52, isNew = true),
        Piece("p4", "Silver crescent", "m4", 690_000, null, 2.2, "925", "1 topaz, 4 mm", p(ItemType.Pendant, 3, Metal.Silver, StoneColor.Topaz).first, p(ItemType.Pendant, 3, Metal.Silver, StoneColor.Topaz).second, listOf("42 cm", "45 cm"), 1, 4.6, 18, isNew = true),
        Piece("p5", "Halo ring with sapphire", "m6", 8_400_000, null, 3.0, "750", "1 sapphire, 5 mm; 14 diamonds", p(ItemType.Ring, 1, Metal.WhiteGold, StoneColor.Sapphire).first, p(ItemType.Ring, 1, Metal.WhiteGold, StoneColor.Sapphire).second, listOf("16", "16.5", "17", "17.5"), 3, 4.9, 12),
        Piece("p6", "Tennis bracelet", "m1", 12_900_000, null, 9.5, "585", "26 lab-grown diamonds, 2.5 mm", p(ItemType.Bracelet, 0, Metal.YellowGold).first, p(ItemType.Bracelet, 0, Metal.YellowGold).second, listOf("16 cm", "17 cm", "18 cm"), 4, 5.0, 9),
        Piece("p7", "Bukhara chandelier earrings", "m5", 5_600_000, null, 5.2, "585", "6 rubies, 3 mm", p(ItemType.Earrings, 3, Metal.YellowGold, StoneColor.Ruby, ornament = true).first, p(ItemType.Earrings, 3, Metal.YellowGold, StoneColor.Ruby).second, listOf("One size"), 5, 5.0, 3, isNew = true),
        Piece("p8", "Men's signet ring", "m7", 3_300_000, null, 6.0, "585", "No stones", p(ItemType.Ring, 5, Metal.YellowGold, stones = false, band = BandWidth.Wide, ornament = true).first, p(ItemType.Ring, 5, Metal.YellowGold, stones = false).second, listOf("19", "20", "21", "22"), 4, 4.5, 11),
        Piece("p9", "Emerald teardrop pendant", "m6", 5_100_000, null, 2.6, "585", "1 emerald, 7 × 9 mm", p(ItemType.Pendant, 0, Metal.YellowGold, StoneColor.Emerald).first, p(ItemType.Pendant, 0, Metal.YellowGold, StoneColor.Emerald).second, listOf("45 cm"), 2, 4.8, 26),
        Piece("p10", "Rope chain", "m3", 4_750_000, null, 6.5, "585", "No stones", p(ItemType.Chain, 1, Metal.YellowGold, stones = false).first, p(ItemType.Chain, 1, Metal.YellowGold, stones = false).second, listOf("45 cm", "50 cm", "55 cm"), 1, 4.7, 40),
    )

    fun piece(id: String) = pieces.first { it.id == id }

    private val customSteps = listOf(
        OrderStep("Order confirmed", "2 Dec", true),
        OrderStep("Final design sent for approval", "3 Dec", true, photos = 1),
        OrderStep("Design approved", "3 Dec", true),
        OrderStep("Materials bought", "4 Dec", true, note = "Gold 585 and a 5 mm lab-grown diamond"),
        OrderStep("Wax or 3D model ready", "5 Dec", true, photos = 2),
        OrderStep("Cast in metal", "6 Dec", true, photos = 2),
        OrderStep("Stones set and engraving done", null, false),
        OrderStep("Polished and quality checked", null, false),
        OrderStep("Purity mark applied", null, false),
        OrderStep("Final photos sent, balance requested", null, false),
        OrderStep("Packed and handed over", null, false),
    )

    val customerOrders: List<Order> = listOf(
        Order(
            "o1", "#1042", "Halo engagement ring", "m1", "Malika", custom = true,
            status = "In production", statusKind = OrderStatusKind.InProgress, nextStep = "Stones set and engraving",
            dueDate = "14 December", total = 7_400_000, paid = 3_700_000,
            params = p(ItemType.Ring, 1, Metal.WhiteGold).first, style = p(ItemType.Ring, 1, Metal.WhiteGold).second, steps = customSteps,
        ),
        Order(
            "o2", "#1031", "Rose gold hoops", "m3", "Malika", custom = false,
            status = "Shipped", statusKind = OrderStatusKind.InProgress, nextStep = "Courier arrives today",
            dueDate = "Today", total = 2_950_000, paid = 2_950_000,
            params = p(ItemType.Earrings, 2, Metal.RoseGold).first, style = p(ItemType.Earrings, 2, Metal.RoseGold).second,
            steps = listOf(OrderStep("Paid", "1 Dec", true), OrderStep("Packed", "2 Dec", true, photos = 1), OrderStep("Shipped", "5 Dec", true), OrderStep("Delivered", null, false)),
        ),
        Order(
            "o3", "#0987", "Samarkand medallion", "m2", "Malika", custom = false,
            status = "Completed", statusKind = OrderStatusKind.Done, nextStep = "Leave a review",
            dueDate = "12 November", total = 3_790_000, paid = 3_790_000,
            params = p(ItemType.Pendant, 2, Metal.YellowGold, StoneColor.Ruby, ornament = true).first, style = p(ItemType.Pendant, 2, Metal.YellowGold, StoneColor.Ruby).second,
            steps = listOf(OrderStep("Paid", "5 Nov", true), OrderStep("Packed", "6 Nov", true), OrderStep("Shipped", "8 Nov", true), OrderStep("Delivered", "12 Nov", true)),
        ),
    )

    val masterOrders: List<Order> = listOf(
        customerOrders[0].copy(id = "mo1", customerName = "Malika"),
        Order(
            "mo2", "#1045", "Three-stone ring", "m1", "Shahnoza", custom = true,
            status = "Design approval", statusKind = OrderStatusKind.ActionNeeded, nextStep = "Send the final design",
            dueDate = "20 December", total = 6_100_000, paid = 3_050_000,
            params = p(ItemType.Ring, 2, Metal.YellowGold, StoneColor.Emerald).first, style = p(ItemType.Ring, 2, Metal.YellowGold, StoneColor.Emerald).second,
            steps = customSteps.mapIndexed { i, s -> s.copy(done = i < 1, date = if (i < 1) "6 Dec" else null, photos = 0, note = "") },
        ),
        Order(
            "mo3", "#1039", "Solitaire studs", "m1", "Kamola", custom = false,
            status = "Paid", statusKind = OrderStatusKind.ActionNeeded, nextStep = "Pack and book a courier",
            dueDate = "7 December", total = 4_300_000, paid = 4_300_000,
            params = p(ItemType.Earrings, 1, Metal.WhiteGold).first, style = p(ItemType.Earrings, 1, Metal.WhiteGold).second,
            steps = listOf(OrderStep("Paid", "5 Dec", true), OrderStep("Packed", null, false), OrderStep("Shipped", null, false), OrderStep("Delivered", null, false)),
        ),
        Order(
            "mo4", "#1028", "Tennis bracelet", "m1", "Dildora", custom = true,
            status = "In production", statusKind = OrderStatusKind.Problem, nextStep = "Polish and quality check", late = true,
            dueDate = "5 December", total = 13_200_000, paid = 6_600_000,
            params = p(ItemType.Bracelet, 0, Metal.YellowGold).first, style = p(ItemType.Bracelet, 0, Metal.YellowGold).second,
            steps = customSteps.mapIndexed { i, s -> s.copy(done = i < 7, date = if (i < 7) "${20 + i} Nov" else null) },
        ),
        Order(
            "mo5", "#1012", "Halo ring with sapphire", "m1", "Feruza", custom = false,
            status = "Completed", statusKind = OrderStatusKind.Done, nextStep = "Review received ★ 5",
            dueDate = "28 November", total = 8_400_000, paid = 8_400_000,
            params = p(ItemType.Ring, 1, Metal.WhiteGold, StoneColor.Sapphire).first, style = p(ItemType.Ring, 1, Metal.WhiteGold, StoneColor.Sapphire).second,
            steps = listOf(OrderStep("Paid", "20 Nov", true), OrderStep("Packed", "21 Nov", true), OrderStep("Shipped", "22 Nov", true), OrderStep("Delivered", "24 Nov", true)),
        ),
    )

    val quoteRequests: List<QuoteRequest> = listOf(
        QuoteRequest("q1", "Malika", "Tashkent", "Flower cluster ring", "5–7 million so'm", "By 25 December", "5 480 000 – 6 120 000 so'm", 18,
            p(ItemType.Ring, 4, Metal.RoseGold, StoneColor.Pink).first, p(ItemType.Ring, 4, Metal.RoseGold, StoneColor.Pink).second),
        QuoteRequest("q2", "Aziza", "Tashkent", "Medallion with ornament", "Up to 4 million so'm", "By 10 January", "3 260 000 – 3 710 000 so'm", 9,
            p(ItemType.Pendant, 2, Metal.YellowGold, StoneColor.Emerald, ornament = true).first, p(ItemType.Pendant, 2, Metal.YellowGold, StoneColor.Emerald).second),
        QuoteRequest("q3", "Jasur", "Chirchiq", "Men's signet ring", "No budget given", "Any date", "3 900 000 – 4 600 000 so'm", 22,
            p(ItemType.Ring, 5, Metal.YellowGold, stones = false, band = BandWidth.Wide).first, p(ItemType.Ring, 5, Metal.YellowGold, stones = false).second),
    )

    val friends: List<Friend> = listOf(
        Friend("f1", "Aziza Karimova", "13 December", 7, sizeSaved = true, wishlist = 4),
        Friend("f2", "Jasur Toshmatov", "19 December", 13, sizeSaved = false, wishlist = 2),
        Friend("f3", "Kamola Rahimova", "2 February", 58, sizeSaved = true, wishlist = 6),
        Friend("f4", "Dilshod Aliyev", null, null, sizeSaved = false, wishlist = 0),
        Friend("f5", "Madina Yusupova", "30 March", 114, sizeSaved = true, wishlist = 3),
    )

    val friendRequests = listOf("Shahzoda Ergasheva", "Bekzod Nurmatov")

    val notifications = listOf(
        Triple("Dilnoza's Workshop", "Cast in metal for your ring. See the photos.", "2 h"),
        Triple("Oltin Usta", "Your hoops are on their way. Your code: 4821.", "5 h"),
        Triple("nodir", "Aziza's birthday is next week. Gift something?", "1 d"),
        Triple("Registan Jewels", "How is your medallion? Rate your master.", "3 d"),
    )
}
