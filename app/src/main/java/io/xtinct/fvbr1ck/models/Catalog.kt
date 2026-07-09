package io.xtinct.fvbr1ck.models

/**
 * Default 15-piece garment catalog, mirroring `Catalog.swift`.
 */
object Catalog {
    val default: List<Garment> = listOf(
        // Tops
        Garment("top-1", "Oxford Shirt",       GarmentCategory.TOP,       FabricType.COTTON,   "#e8e0d5", "Cream"),
        Garment("top-2", "Silk Blouse",        GarmentCategory.TOP,       FabricType.SILK,     "#2c3e50", "Midnight"),
        Garment("top-3", "Denim Jacket",       GarmentCategory.TOP,       FabricType.DENIM,    "#4a6fa5", "Indigo"),
        Garment("top-4", "Cashmere Crewneck",  GarmentCategory.TOP,       FabricType.CASHMERE, "#d4b89a", "Camel"),

        // Bottoms
        Garment("bottom-1", "Linen Trousers",   GarmentCategory.BOTTOM,    FabricType.LINEN,   "#c9b99a", "Sand"),
        Garment("bottom-2", "Silk Skirt",       GarmentCategory.BOTTOM,    FabricType.SILK,    "#8b5e83", "Plum"),
        Garment("bottom-3", "Raw Denim Jeans",  GarmentCategory.BOTTOM,    FabricType.DENIM,   "#1c2c4c", "Indigo"),
        Garment("bottom-4", "Velvet Pants",     GarmentCategory.BOTTOM,    FabricType.VELVET,  "#6b3e8e", "Iris"),

        // Shoes
        Garment("shoes-1", "Canvas Sneakers",   GarmentCategory.SHOES,     FabricType.CANVAS,  "#f5f5f0", "Off White"),
        Garment("shoes-2", "Leather Loafers",   GarmentCategory.SHOES,     FabricType.LEATHER, "#2d2d2d", "Onyx"),
        Garment("shoes-3", "Suede Boots",       GarmentCategory.SHOES,     FabricType.SUEDE,   "#5c3d2e", "Walnut"),

        // Outerwear
        Garment("outer-1", "Cotton Trench",     GarmentCategory.OUTERWEAR, FabricType.COTTON,  "#c8a882", "Camel"),
        Garment("outer-2", "Tweed Blazer",      GarmentCategory.OUTERWEAR, FabricType.TWEED,   "#4a4a4a", "Charcoal"),
        Garment("outer-3", "Silk Evening Coat", GarmentCategory.OUTERWEAR, FabricType.SILK,    "#1a1a2e", "Midnight Navy"),
        Garment("outer-4", "Wool Overcoat",     GarmentCategory.OUTERWEAR, FabricType.WOOL,    "#8b6b5b", "Earth"),

        // Accessories
        Garment("acc-1", "Leather Belt",       GarmentCategory.ACCESSORIES, FabricType.LEATHER, "#2d2d2d", "Onyx")
    )
}
