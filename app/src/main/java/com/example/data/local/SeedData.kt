package com.example.data.local

import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DepartmentEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.PresetShiftEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.PurchaseInvoiceEntity
import com.example.data.local.entity.PurchaseItemEntity
import com.example.data.local.entity.SaleOrderEntity
import com.example.data.local.entity.SaleOrderItemEntity
import com.example.data.local.entity.SpoilageLogEntity
import com.example.data.local.entity.StoreSettingsEntity

object SeedData {
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun defaultSettings(): StoreSettingsEntity = StoreSettingsEntity()

    fun defaultPresetShifts(): List<PresetShiftEntity> = listOf(
        PresetShiftEntity(canonicalShift = "OFF", labelAr = "إجازة", isDayOff = true, sortOrder = 1),
        PresetShiftEntity(canonicalShift = "8:00 PM to 7:00 AM", labelAr = "من 8 مساءً إلى 7 صباحًا", sortOrder = 2),
        PresetShiftEntity(canonicalShift = "6:00 PM to 5:00 AM", labelAr = "من 6 مساءً إلى 5 صباحًا", sortOrder = 3),
        PresetShiftEntity(canonicalShift = "11:00 PM to 10:00 AM", labelAr = "من 11 مساءً إلى 10 صباحًا", sortOrder = 4),
        PresetShiftEntity(canonicalShift = "11:00 AM to 10:00 PM", labelAr = "من 11 صباحًا إلى 10 مساءً", sortOrder = 5),
        PresetShiftEntity(canonicalShift = "7:00 AM to 7:00 PM", labelAr = "من 7 صباحًا إلى 7 مساءً", sortOrder = 6),
        PresetShiftEntity(canonicalShift = "7:00 PM to 6:00 AM", labelAr = "من 7 مساءً إلى 6 صباحًا", sortOrder = 7),
        PresetShiftEntity(canonicalShift = "11:00 PM to 11:00 AM", labelAr = "من 11 مساءً إلى 11 صباحًا", sortOrder = 8),
        PresetShiftEntity(canonicalShift = "7:00 PM to 9:00 PM", labelAr = "من 7 مساءً إلى 9 مساءً", sortOrder = 9),
        PresetShiftEntity(canonicalShift = "9:00 PM to 1:00 PM", labelAr = "من 9 مساءً إلى 1 مساءً", sortOrder = 10),
        PresetShiftEntity(canonicalShift = "10:00 PM to 10:00 AM", labelAr = "من 10 مساءً إلى 10 صباحًا", sortOrder = 11),
        PresetShiftEntity(canonicalShift = "7:00 PM to 7:00 AM", labelAr = "من 7 مساءً إلى 7 صباحًا", sortOrder = 12),
        PresetShiftEntity(canonicalShift = "4:00 PM to 3:00 AM", labelAr = "من 4 عصرًا إلى 3 فجرًا", sortOrder = 13),
        PresetShiftEntity(canonicalShift = "9:00 AM to 5:00 PM", labelAr = "من 9 صباحًا إلى 5 مساءً", sortOrder = 14)
    )

    fun defaultDepartments(): List<DepartmentEntity> = listOf(
        DepartmentEntity(
            code = "veg_fruits",
            nameEn = "Vegetables & Fruits",
            nameAr = "الخضار والفاكهة",
            iconKey = "eco",
            colorHex = 0xFF16A34AL,
            sortOrder = 1
        ),
        DepartmentEntity(
            code = "cheese_dairy",
            nameEn = "Cheese & Dairy",
            nameAr = "الأجبان والألبان",
            iconKey = "dairy",
            colorHex = 0xFF0284C7L,
            sortOrder = 2
        ),
        DepartmentEntity(
            code = "meat_frozen",
            nameEn = "Meat & Frozen",
            nameAr = "اللحوم والمجمدات",
            iconKey = "meat",
            colorHex = 0xFFDC2626L,
            sortOrder = 3
        ),
        DepartmentEntity(
            code = "beverages",
            nameEn = "Beverages & Juices",
            nameAr = "المشروبات والعصائر",
            iconKey = "drink",
            colorHex = 0xFFD97706L,
            sortOrder = 4
        ),
        DepartmentEntity(
            code = "grocery_canned",
            nameEn = "Grocery & Canned Goods",
            nameAr = "البقالة والمعلبات",
            iconKey = "grocery",
            colorHex = 0xFF7C3AEDL,
            sortOrder = 5
        ),
        DepartmentEntity(
            code = "bakery",
            nameEn = "Bakery & Pastries",
            nameAr = "المخبوزات والحلويات",
            iconKey = "bakery",
            colorHex = 0xFFEA580CL,
            sortOrder = 6
        ),
        DepartmentEntity(
            code = "detergents",
            nameEn = "Detergents & Paper Goods",
            nameAr = "المنظفات والورقيات",
            iconKey = "cleaning",
            colorHex = 0xFF0D9488L,
            sortOrder = 7
        )
    )

    fun defaultProducts(deptIdsByCode: Map<String, Long>, now: Long = System.currentTimeMillis()): List<ProductEntity> {
        val veg = deptIdsByCode["veg_fruits"] ?: 1L
        val dairy = deptIdsByCode["cheese_dairy"] ?: 2L
        val meat = deptIdsByCode["meat_frozen"] ?: 3L
        val bev = deptIdsByCode["beverages"] ?: 4L
        val groc = deptIdsByCode["grocery_canned"] ?: 5L
        val bak = deptIdsByCode["bakery"] ?: 6L
        val det = deptIdsByCode["detergents"] ?: 7L

        return listOf(
            // 1. Vegetables & Fruits (KG)
            ProductEntity(departmentId = veg, nameEn = "Fresh Tomatoes", nameAr = "طماطم طازجة", barcode = "2000010000011", unitType = "KG", purchasePrice = 4.5, sellingPrice = 7.5, wholesalePrice = 6.5, stockQty = 42.5, lowStockThreshold = 10.0, expiryDateMillis = now + 5 * DAY_MS),
            ProductEntity(departmentId = veg, nameEn = "Golden Potatoes", nameAr = "بطاطس ذهبية", barcode = "2000010000028", unitType = "KG", purchasePrice = 5.0, sellingPrice = 8.0, wholesalePrice = 7.0, stockQty = 65.0, lowStockThreshold = 15.0, expiryDateMillis = now + 18 * DAY_MS),
            ProductEntity(departmentId = veg, nameEn = "Crisp Cucumber", nameAr = "خيار طازج", barcode = "2000010000035", unitType = "KG", purchasePrice = 5.5, sellingPrice = 8.5, wholesalePrice = 7.5, stockQty = 28.0, lowStockThreshold = 8.0, expiryDateMillis = now + 4 * DAY_MS),
            ProductEntity(departmentId = veg, nameEn = "Sweet Banana", nameAr = "موز طازج", barcode = "2000010000042", unitType = "KG", purchasePrice = 5.0, sellingPrice = 7.5, wholesalePrice = 6.5, stockQty = 19.5, lowStockThreshold = 8.0, expiryDateMillis = now + 3 * DAY_MS),
            ProductEntity(departmentId = veg, nameEn = "Red Apples", nameAr = "تفاح أحمر", barcode = "2000010000059", unitType = "KG", purchasePrice = 8.5, sellingPrice = 12.5, wholesalePrice = 11.0, stockQty = 24.0, lowStockThreshold = 6.0, expiryDateMillis = now + 14 * DAY_MS),

            // 2. Cheese & Dairy
            ProductEntity(departmentId = dairy, nameEn = "Barrel White Cheese", nameAr = "جبنة بيضاء براميلي", barcode = "6221001001014", unitType = "KG", purchasePrice = 28.0, sellingPrice = 36.0, wholesalePrice = 33.0, stockQty = 14.5, lowStockThreshold = 5.0, expiryDateMillis = now + 22 * DAY_MS),
            ProductEntity(departmentId = dairy, nameEn = "Aged Roumy Cheese", nameAr = "جبنة رومي قديمة", barcode = "6221001001021", unitType = "KG", purchasePrice = 42.0, sellingPrice = 54.0, wholesalePrice = 49.0, stockQty = 9.0, lowStockThreshold = 4.0, expiryDateMillis = now + 45 * DAY_MS),
            ProductEntity(departmentId = dairy, nameEn = "Full Cream Milk 1L", nameAr = "حليب كامل الدسم ١ لتر", barcode = "6221001001038", unitType = "PIECE", purchasePrice = 5.5, sellingPrice = 7.5, wholesalePrice = 6.75, stockQty = 38.0, lowStockThreshold = 12.0, expiryDateMillis = now + 6 * DAY_MS),
            ProductEntity(departmentId = dairy, nameEn = "Natural Yogurt Cup", nameAr = "زبادي طبيعي", barcode = "6221001001045", unitType = "PIECE", purchasePrice = 2.0, sellingPrice = 3.0, wholesalePrice = 2.5, stockQty = 11.0, lowStockThreshold = 15.0, expiryDateMillis = now + 3 * DAY_MS), // low stock + near expiry
            ProductEntity(departmentId = dairy, nameEn = "Natural Butter 250g", nameAr = "زبدة طبيعية ٢٥٠ جم", barcode = "6221001001052", unitType = "PIECE", purchasePrice = 14.0, sellingPrice = 18.5, wholesalePrice = 17.0, stockQty = 18.0, lowStockThreshold = 5.0, expiryDateMillis = now + 60 * DAY_MS),

            // 3. Meat & Frozen
            ProductEntity(departmentId = meat, nameEn = "Fresh Minced Beef", nameAr = "لحم مفروم طازج", barcode = "6222002002011", unitType = "KG", purchasePrice = 36.0, sellingPrice = 46.0, wholesalePrice = 42.0, stockQty = 12.0, lowStockThreshold = 4.0, expiryDateMillis = now + 4 * DAY_MS),
            ProductEntity(departmentId = meat, nameEn = "Chicken Fillet / Pane", nameAr = "صدور دجاج بانيه", barcode = "6222002002028", unitType = "KG", purchasePrice = 22.0, sellingPrice = 29.0, wholesalePrice = 26.5, stockQty = 16.5, lowStockThreshold = 5.0, expiryDateMillis = now + 5 * DAY_MS),
            ProductEntity(departmentId = meat, nameEn = "Frozen Beef Kofta 900g", nameAr = "كفتة لحم مجمدة ٩٠٠ جم", barcode = "6222002002035", unitType = "PIECE", purchasePrice = 24.0, sellingPrice = 32.0, wholesalePrice = 29.0, stockQty = 15.0, lowStockThreshold = 5.0, expiryDateMillis = now + 90 * DAY_MS),
            ProductEntity(departmentId = meat, nameEn = "Beef Burgers 10pcs", nameAr = "برجر لحم ١٠ قطع", barcode = "6222002002042", unitType = "PIECE", purchasePrice = 21.0, sellingPrice = 28.0, wholesalePrice = 25.5, stockQty = 4.0, lowStockThreshold = 6.0, expiryDateMillis = now + 75 * DAY_MS), // low stock

            // 4. Beverages & Juices
            ProductEntity(departmentId = bev, nameEn = "Orange Juice 1L", nameAr = "عصير برتقال ١ لتر", barcode = "6223003003018", unitType = "PIECE", purchasePrice = 7.5, sellingPrice = 10.5, wholesalePrice = 9.5, stockQty = 32.0, lowStockThreshold = 10.0, expiryDateMillis = now + 40 * DAY_MS),
            ProductEntity(departmentId = bev, nameEn = "Sparkling Cola 330ml", nameAr = "كولا فوارة ٣٣٠ مل", barcode = "6223003003025", unitType = "PIECE", purchasePrice = 2.5, sellingPrice = 3.5, wholesalePrice = 3.0, stockQty = 72.0, lowStockThreshold = 20.0, expiryDateMillis = now + 180 * DAY_MS),
            ProductEntity(departmentId = bev, nameEn = "Mineral Water 1.5L", nameAr = "مياه معدنية ١.٥ لتر", barcode = "6223003003032", unitType = "PIECE", purchasePrice = 1.5, sellingPrice = 2.5, wholesalePrice = 2.0, stockQty = 96.0, lowStockThreshold = 24.0, expiryDateMillis = now + 300 * DAY_MS),

            // 5. Grocery & Canned Goods
            ProductEntity(departmentId = groc, nameEn = "White Basmati Rice 1kg", nameAr = "أرز بسمتي أبيض ١ كجم", barcode = "6224004004015", unitType = "PIECE", purchasePrice = 6.5, sellingPrice = 9.0, wholesalePrice = 8.0, stockQty = 55.0, lowStockThreshold = 15.0, expiryDateMillis = now + 240 * DAY_MS),
            ProductEntity(departmentId = groc, nameEn = "Sunflower Oil 800ml", nameAr = "زيت عباد الشمس ٨٠٠ مل", barcode = "6224004004022", unitType = "PIECE", purchasePrice = 11.0, sellingPrice = 14.5, wholesalePrice = 13.5, stockQty = 34.0, lowStockThreshold = 10.0, expiryDateMillis = now + 210 * DAY_MS),
            ProductEntity(departmentId = groc, nameEn = "Tomato Paste Jar 400g", nameAr = "برطمان صلصة طماطم ٤٠٠ جم", barcode = "6224004004039", unitType = "PIECE", purchasePrice = 4.5, sellingPrice = 6.5, wholesalePrice = 5.75, stockQty = 40.0, lowStockThreshold = 10.0, expiryDateMillis = now + 180 * DAY_MS),
            ProductEntity(departmentId = groc, nameEn = "Canned Tuna Chunks", nameAr = "تونة قطع مفتتة", barcode = "6224004004046", unitType = "PIECE", purchasePrice = 7.5, sellingPrice = 10.5, wholesalePrice = 9.5, stockQty = 26.0, lowStockThreshold = 8.0, expiryDateMillis = now + 365 * DAY_MS),

            // 6. Bakery & Pastries
            ProductEntity(departmentId = bak, nameEn = "Fresh Bread Pack (5pcs)", nameAr = "عبوة خبز طازج (٥ أرغفة)", barcode = "6225005005012", unitType = "PIECE", purchasePrice = 3.0, sellingPrice = 4.5, wholesalePrice = 4.0, stockQty = 30.0, lowStockThreshold = 10.0, expiryDateMillis = now + 2 * DAY_MS),
            ProductEntity(departmentId = bak, nameEn = "Butter Croissant", nameAr = "كرواسون بالزبدة", barcode = "6225005005029", unitType = "PIECE", purchasePrice = 4.0, sellingPrice = 6.0, wholesalePrice = 5.25, stockQty = 22.0, lowStockThreshold = 8.0, expiryDateMillis = now + 3 * DAY_MS),
            ProductEntity(departmentId = bak, nameEn = "Tea Biscuits Pack", nameAr = "بسكويت شاي سادة", barcode = "6225005005036", unitType = "PIECE", purchasePrice = 2.5, sellingPrice = 4.0, wholesalePrice = 3.5, stockQty = 44.0, lowStockThreshold = 12.0, expiryDateMillis = now + 150 * DAY_MS),

            // 7. Detergents & Paper Goods
            ProductEntity(departmentId = det, nameEn = "Laundry Gel 2.5L", nameAr = "جل غسيل أوتوماتيك ٢.٥ لتر", barcode = "6226006006019", unitType = "PIECE", purchasePrice = 28.0, sellingPrice = 36.0, wholesalePrice = 33.0, stockQty = 16.0, lowStockThreshold = 5.0, expiryDateMillis = null),
            ProductEntity(departmentId = det, nameEn = "Kitchen Towels 6-Roll", nameAr = "مناديل مطبخ ٦ رول", barcode = "6226006006026", unitType = "PIECE", purchasePrice = 12.0, sellingPrice = 16.5, wholesalePrice = 15.0, stockQty = 21.0, lowStockThreshold = 6.0, expiryDateMillis = null),
            ProductEntity(departmentId = det, nameEn = "Dishwashing Liquid 1L", nameAr = "سائل غسيل أطباق ليمون ١ لتر", barcode = "6226006006033", unitType = "PIECE", purchasePrice = 7.0, sellingPrice = 10.0, wholesalePrice = 9.0, stockQty = 3.0, lowStockThreshold = 6.0, expiryDateMillis = null) // low stock
        )
    }

    fun defaultCustomers(now: Long = System.currentTimeMillis()): List<CustomerEntity> = listOf(
        CustomerEntity(name = "Mahmoud Hassan", phone = "0501234567", address = "Al Rigga St, Bldg 14, Apt 4", creditBalance = 85.0, createdAt = now),
        CustomerEntity(name = "Nadia Mansour", phone = "0529876543", address = "Al Nahda 2, Tower 28, Floor 2", creditBalance = 0.0, createdAt = now),
        CustomerEntity(name = "Karim Adel", phone = "0555443322", address = "Jumeirah St, Villa 3", creditBalance = 40.0, createdAt = now)
    )

    fun defaultEmployees(): List<EmployeeEntity> = listOf(
        // 1. Ahmed Cashier
        EmployeeEntity(
            nameEn = "Ahmed Cashier",
            nameAr = "أحمد كاشير",
            role = "CASHIER",
            phone = "01001112201",
            isCourier = false,
            regularShift = "8:00 PM to 7:00 AM",
            satShift = "8:00 PM to 7:00 AM",
            sunShift = "8:00 PM to 7:00 AM",
            monShift = "OFF",
            tueShift = "8:00 PM to 7:00 AM",
            wedShift = "8:00 PM to 7:00 AM",
            thuShift = "8:00 PM to 7:00 AM",
            friShift = "8:00 PM to 7:00 AM",
            baseSalary = 3200.0,
            advances = 200.0,
            bonuses = 150.0,
            deductions = 0.0,
            sortOrder = 1
        ),
        // 2. Tambeer
        EmployeeEntity(
            nameEn = "Tambeer",
            nameAr = "تمبير",
            role = "COURIER",
            phone = "0500111202",
            isCourier = true,
            regularShift = "6:00 PM to 5:00 AM",
            satShift = "6:00 PM to 5:00 AM",
            sunShift = "OFF",
            monShift = "6:00 PM to 5:00 AM",
            tueShift = "6:00 PM to 5:00 AM",
            wedShift = "6:00 PM to 5:00 AM",
            thuShift = "6:00 PM to 5:00 AM",
            friShift = "6:00 PM to 5:00 AM",
            baseSalary = 2800.0,
            advances = 150.0,
            bonuses = 200.0,
            deductions = 0.0,
            sortOrder = 2
        ),
        // 3. Ahmed Waheed
        // Mon: 8:00 PM to 7:00 AM (highlighted as modified shift)
        // Wed: 7:00 AM to 7:00 PM (highlighted as modified shift)
        // Tue & Thu: 11:00 AM to 10:00 PM (styled in normal white/default styling without red highlight!)
        EmployeeEntity(
            nameEn = "Ahmed Waheed",
            nameAr = "أحمد وحيد",
            role = "MANAGER",
            phone = "0500111203",
            isCourier = false,
            regularShift = "11:00 PM to 10:00 AM",
            satShift = "11:00 PM to 10:00 AM",
            sunShift = "11:00 PM to 10:00 AM",
            monShift = "8:00 PM to 7:00 AM",
            tueShift = "11:00 AM to 10:00 PM",
            wedShift = "7:00 AM to 7:00 PM",
            thuShift = "11:00 AM to 10:00 PM",
            friShift = "11:00 PM to 10:00 AM",
            monModified = true,
            tueModified = false,
            wedModified = true,
            thuModified = false,
            baseSalary = 4500.0,
            advances = 0.0,
            bonuses = 300.0,
            deductions = 0.0,
            sortOrder = 3
        ),
        // 4. Ahmed Salem
        EmployeeEntity(
            nameEn = "Ahmed Salem",
            nameAr = "أحمد سالم",
            role = "STAFF",
            phone = "0500111204",
            isCourier = false,
            regularShift = "7:00 PM to 6:00 AM",
            satShift = "7:00 PM to 6:00 AM",
            sunShift = "7:00 PM to 6:00 AM",
            monShift = "7:00 PM to 6:00 AM",
            tueShift = "7:00 PM to 6:00 AM",
            wedShift = "OFF",
            thuShift = "7:00 PM to 6:00 AM",
            friShift = "7:00 PM to 6:00 AM",
            baseSalary = 2600.0,
            advances = 100.0,
            bonuses = 100.0,
            deductions = 0.0,
            sortOrder = 4
        ),
        // 5. Yahya
        EmployeeEntity(
            nameEn = "Yahya",
            nameAr = "يحيى",
            role = "COURIER",
            phone = "0500111205",
            isCourier = true,
            regularShift = "7:00 PM to 6:00 AM",
            satShift = "7:00 PM to 6:00 AM",
            sunShift = "7:00 PM to 6:00 AM",
            monShift = "7:00 PM to 6:00 AM",
            tueShift = "7:00 PM to 6:00 AM",
            wedShift = "7:00 PM to 6:00 AM",
            thuShift = "OFF",
            friShift = "7:00 PM to 6:00 AM",
            baseSalary = 2700.0,
            advances = 200.0,
            bonuses = 150.0,
            deductions = 50.0,
            sortOrder = 5
        ),
        // 6. Ahmed El-Naggar
        // Sun: 6:00 PM to 5:00 AM (modified), Thu: 7:00 AM to 7:00 PM (modified), Fri: Day Off
        EmployeeEntity(
            nameEn = "Ahmed El-Naggar",
            nameAr = "أحمد النجار",
            role = "STAFF",
            phone = "0500111206",
            isCourier = false,
            regularShift = "11:00 PM to 11:00 AM",
            satShift = "11:00 PM to 11:00 AM",
            sunShift = "6:00 PM to 5:00 AM",
            monShift = "11:00 PM to 11:00 AM",
            tueShift = "11:00 PM to 11:00 AM",
            wedShift = "11:00 PM to 11:00 AM",
            thuShift = "7:00 AM to 7:00 PM",
            friShift = "OFF",
            sunModified = true,
            thuModified = true,
            baseSalary = 3100.0,
            advances = 0.0,
            bonuses = 200.0,
            deductions = 0.0,
            sortOrder = 6
        ),
        // 7. Islam
        EmployeeEntity(
            nameEn = "Islam",
            nameAr = "إسلام",
            role = "STAFF",
            phone = "0500111207",
            isCourier = false,
            regularShift = "7:00 PM to 9:00 PM",
            satShift = "7:00 PM to 9:00 PM",
            sunShift = "7:00 PM to 9:00 PM",
            monShift = "7:00 PM to 9:00 PM",
            tueShift = "7:00 PM to 9:00 PM",
            wedShift = "7:00 PM to 9:00 PM",
            thuShift = "7:00 PM to 9:00 PM",
            friShift = "7:00 PM to 9:00 PM",
            baseSalary = 1500.0,
            advances = 0.0,
            bonuses = 100.0,
            deductions = 0.0,
            sortOrder = 7
        ),
        // 8. Shams
        EmployeeEntity(
            nameEn = "Shams",
            nameAr = "شمس",
            role = "STAFF",
            phone = "0500111208",
            isCourier = false,
            regularShift = "9:00 PM to 1:00 PM",
            satShift = "9:00 PM to 1:00 PM",
            sunShift = "9:00 PM to 1:00 PM",
            monShift = "9:00 PM to 1:00 PM",
            tueShift = "9:00 PM to 1:00 PM",
            wedShift = "9:00 PM to 1:00 PM",
            thuShift = "9:00 PM to 1:00 PM",
            friShift = "9:00 PM to 1:00 PM",
            baseSalary = 2900.0,
            advances = 100.0,
            bonuses = 0.0,
            deductions = 0.0,
            sortOrder = 8
        ),
        // 9. Mounir
        EmployeeEntity(
            nameEn = "Mounir",
            nameAr = "منير",
            role = "STAFF",
            phone = "0500111209",
            isCourier = false,
            regularShift = "10:00 PM to 10:00 AM",
            satShift = "OFF",
            sunShift = "10:00 PM to 10:00 AM",
            monShift = "10:00 PM to 10:00 AM",
            tueShift = "10:00 PM to 10:00 AM",
            wedShift = "10:00 PM to 10:00 AM",
            thuShift = "10:00 PM to 10:00 AM",
            friShift = "10:00 PM to 10:00 AM",
            baseSalary = 2900.0,
            advances = 0.0,
            bonuses = 150.0,
            deductions = 0.0,
            sortOrder = 9
        ),
        // 10. Ayman
        // Thu: Day Off, Fri: 4:00 PM to 3:00 AM (modified)
        EmployeeEntity(
            nameEn = "Ayman",
            nameAr = "أيمن",
            role = "COURIER",
            phone = "0500111210",
            isCourier = true,
            regularShift = "7:00 PM to 7:00 AM",
            satShift = "7:00 PM to 7:00 AM",
            sunShift = "7:00 PM to 7:00 AM",
            monShift = "7:00 PM to 7:00 AM",
            tueShift = "7:00 PM to 7:00 AM",
            wedShift = "7:00 PM to 7:00 AM",
            thuShift = "OFF",
            friShift = "4:00 PM to 3:00 AM",
            friModified = true,
            baseSalary = 3000.0,
            advances = 250.0,
            bonuses = 150.0,
            deductions = 0.0,
            sortOrder = 10
        )
    )

    fun sampleExpenses(now: Long = System.currentTimeMillis()): List<ExpenseEntity> = listOf(
        ExpenseEntity(
            category = "ELECTRICITY",
            title = "Refrigeration & Store Electricity",
            amount = 650.0,
            notes = "Monthly meter installment",
            createdAt = now - 2 * 3600_000L
        ),
        ExpenseEntity(
            category = "PACKAGING",
            title = "Shopping Bags & Stretch Film",
            amount = 180.0,
            notes = "POS and dairy counter",
            createdAt = now - 8 * 3600_000L
        )
    )

    fun sampleSpoilage(products: List<ProductEntity>, now: Long = System.currentTimeMillis()): List<SpoilageLogEntity> {
        val tomatoes = products.firstOrNull { it.barcode == "2000010000011" } ?: return emptyList()
        return listOf(
            SpoilageLogEntity(
                productId = tomatoes.id,
                productNameEn = tomatoes.nameEn,
                productNameAr = tomatoes.nameAr,
                departmentNameEn = "Vegetables & Fruits",
                departmentNameAr = "الخضار والفاكهة",
                quantity = 2.0,
                unitCost = tomatoes.purchasePrice,
                lossValue = 2.0 * tomatoes.purchasePrice,
                reason = "Bruised produce sorted out",
                createdAt = now - 5 * 3600_000L
            )
        )
    }

    fun samplePurchase(products: List<ProductEntity>, now: Long = System.currentTimeMillis()): Pair<PurchaseInvoiceEntity, List<PurchaseItemEntity>>? {
        val milk = products.firstOrNull { it.barcode == "6221001001038" } ?: return null
        val rice = products.firstOrNull { it.barcode == "6224004004015" } ?: return null
        val items = listOf(
            PurchaseItemEntity(
                purchaseId = 0,
                productId = milk.id,
                productNameEn = milk.nameEn,
                productNameAr = milk.nameAr,
                barcode = milk.barcode,
                quantity = 24.0,
                unitCost = milk.purchasePrice,
                lineTotal = 24.0 * milk.purchasePrice
            ),
            PurchaseItemEntity(
                purchaseId = 0,
                productId = rice.id,
                productNameEn = rice.nameEn,
                productNameAr = rice.nameAr,
                barcode = rice.barcode,
                quantity = 30.0,
                unitCost = rice.purchasePrice,
                lineTotal = 30.0 * rice.purchasePrice
            )
        )
        val invoice = PurchaseInvoiceEntity(
            invoiceNumber = "PUR-1001",
            supplierName = "Al-Nile Wholesale Distribution",
            totalAmount = items.sumOf { it.lineTotal },
            notes = "Morning restock",
            createdAt = now - 12 * 3600_000L
        )
        return invoice to items
    }

    fun sampleOrders(
        products: List<ProductEntity>,
        employees: List<EmployeeEntity>,
        customers: List<CustomerEntity>,
        now: Long = System.currentTimeMillis()
    ): List<Pair<SaleOrderEntity, List<SaleOrderItemEntity>>> {
        val tomatoes = products.firstOrNull { it.barcode == "2000010000011" } ?: return emptyList()
        val cheese = products.firstOrNull { it.barcode == "6221001001014" } ?: return emptyList()
        val cola = products.firstOrNull { it.barcode == "6223003003025" } ?: return emptyList()
        val tambeer = employees.firstOrNull { it.isCourier }
        val customer = customers.firstOrNull()

        val posItems = listOf(
            SaleOrderItemEntity(
                orderId = 0,
                productId = tomatoes.id,
                productNameEn = tomatoes.nameEn,
                productNameAr = tomatoes.nameAr,
                barcode = tomatoes.barcode,
                unitType = tomatoes.unitType,
                quantity = 1.5,
                unitPrice = tomatoes.sellingPrice,
                unitCost = tomatoes.purchasePrice,
                lineTotal = 1.5 * tomatoes.sellingPrice
            ),
            SaleOrderItemEntity(
                orderId = 0,
                productId = cola.id,
                productNameEn = cola.nameEn,
                productNameAr = cola.nameAr,
                barcode = cola.barcode,
                unitType = cola.unitType,
                quantity = 4.0,
                unitPrice = cola.sellingPrice,
                unitCost = cola.purchasePrice,
                lineTotal = 4.0 * cola.sellingPrice
            )
        )
        val posOrder = SaleOrderEntity(
            invoiceNumber = "INV-1001",
            orderType = "POS",
            paymentMethod = "CASH",
            subtotal = posItems.sumOf { it.lineTotal },
            grandTotal = posItems.sumOf { it.lineTotal },
            totalCost = posItems.sumOf { it.unitCost * it.quantity },
            deliveryStatus = "COMPLETED",
            createdAt = now - 3 * 3600_000L
        )

        val delItems = listOf(
            SaleOrderItemEntity(
                orderId = 0,
                productId = cheese.id,
                productNameEn = cheese.nameEn,
                productNameAr = cheese.nameAr,
                barcode = cheese.barcode,
                unitType = cheese.unitType,
                quantity = 0.5,
                unitPrice = cheese.sellingPrice,
                unitCost = cheese.purchasePrice,
                lineTotal = 0.5 * cheese.sellingPrice
            ),
            SaleOrderItemEntity(
                orderId = 0,
                productId = cola.id,
                productNameEn = cola.nameEn,
                productNameAr = cola.nameAr,
                barcode = cola.barcode,
                unitType = cola.unitType,
                quantity = 2.0,
                unitPrice = cola.sellingPrice,
                unitCost = cola.purchasePrice,
                lineTotal = 2.0 * cola.sellingPrice
            )
        )
        val delSubtotal = delItems.sumOf { it.lineTotal }
        val delOrder1 = SaleOrderEntity(
            invoiceNumber = "INV-1002",
            orderType = "DELIVERY",
            paymentMethod = "CASH",
            subtotal = delSubtotal,
            deliveryFee = 10.0,
            grandTotal = delSubtotal + 10.0,
            totalCost = delItems.sumOf { it.unitCost * it.quantity },
            customerId = customer?.id,
            customerName = customer?.name ?: "Mahmoud Hassan",
            customerPhone = customer?.phone ?: "0501234567",
            deliveryAddress = customer?.address ?: "Al Rigga St, Bldg 14, Apt 4",
            courierId = tambeer?.id,
            courierName = tambeer?.nameEn ?: "Tambeer",
            deliveryStatus = "DELIVERED_COLLECTED",
            isCourierSettled = false,
            createdAt = now - 90 * 60_000L
        )

        val delOrder2 = SaleOrderEntity(
            invoiceNumber = "INV-1003",
            orderType = "DELIVERY",
            paymentMethod = "CASH",
            subtotal = 18.0,
            deliveryFee = 10.0,
            grandTotal = 28.0,
            totalCost = 14.0,
            customerName = "Nadia Mansour",
            customerPhone = "0529876543",
            deliveryAddress = "Al Nahda 2, Tower 28, Floor 2",
            courierId = tambeer?.id,
            courierName = tambeer?.nameEn ?: "Tambeer",
            deliveryStatus = "OUT_FOR_DELIVERY",
            isCourierSettled = false,
            createdAt = now - 25 * 60_000L
        )
        val delItems2 = listOf(
            SaleOrderItemEntity(
                orderId = 0,
                productId = cheese.id,
                productNameEn = cheese.nameEn,
                productNameAr = cheese.nameAr,
                barcode = cheese.barcode,
                unitType = cheese.unitType,
                quantity = 0.5,
                unitPrice = cheese.sellingPrice,
                unitCost = cheese.purchasePrice,
                lineTotal = 18.0
            )
        )

        return listOf(posOrder to posItems, delOrder1 to delItems, delOrder2 to delItems2)
    }
}
