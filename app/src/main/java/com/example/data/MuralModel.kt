package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteMural(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val imageUrl: String,
    val category: String,
    val vibe: String,
    val addedTime: Long = System.currentTimeMillis()
)

data class Mural(
    val id: String,
    val title: String,
    val artist: String,
    val imageUrl: String,
    val description: String,
    val category: String,
    val vibe: String,
    val colorAccent: Long, // Hex color value
    val isAsset: Boolean = false,
    // Time-Synced Dynamic environments
    val hasTimeTransitions: Boolean = false,
    val morningGradient: List<Long> = emptyList(),
    val noonGradient: List<Long> = emptyList(),
    val sunsetGradient: List<Long> = emptyList(),
    val nightGradient: List<Long> = emptyList()
)

object MuralSeedData {
    val categories = listOf("All", "Cyberpunk", "Cosmic", "Mythological", "Nature", "Aesthetics")
    
    val vibes = listOf(
        "All Vibes",
        "Mafia-Boss Aura",
        "Neon Cyberpunk",
        "Cozy Cabin",
        "High-End Luxury"
    )

    val murals = listOf(
        Mural(
            id = "mural_1",
            title = "Neo-Shinjuku Torrent",
            artist = "Saito Kenji",
            imageUrl = "https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&w=1200&q=80",
            description = "A massive ultra-wide digital canvas depicting the glowing veins of Tokyo's neon alleys during a midnight shower. Tailored for continuous multi-screen swiping.",
            category = "Cyberpunk",
            vibe = "Neon Cyberpunk",
            colorAccent = 0xFFFF007F,
            hasTimeTransitions = true,
            morningGradient = listOf(0xFF7A88FF, 0xFFFFEAA7, 0xFFFF7675),
            noonGradient = listOf(0xFF2980B9, 0xFF6DD5FA, 0xFFFFFFFF),
            sunsetGradient = listOf(0xFFE80854, 0xFFFF7E17, 0xFF4A154B),
            nightGradient = listOf(0xFF0F2027, 0xFF203A43, 0xFF2C5364)
        ),
        Mural(
            id = "mural_2",
            title = "Crimson Dragon Tapestry",
            artist = "Mei-Ling Zhou",
            imageUrl = "https://images.unsplash.com/photo-1578301978693-85fa9c0320b9?auto=format&fit=crop&w=1200&q=80",
            description = "An intricate oriental textile design featuring a majestic rising crimson dragon embroidered in solid gold thread over royal silk.",
            category = "Mythological",
            vibe = "Mafia-Boss Aura",
            colorAccent = 0xFFD4AF37,
            hasTimeTransitions = false
        ),
        Mural(
            id = "mural_3",
            title = "Andromeda Sprawl",
            artist = "Dr. Helen Vance",
            imageUrl = "https://images.unsplash.com/photo-1506318137071-a8e063b4bec0?auto=format&fit=crop&w=1200&q=80",
            description = "High-definition deep-space photography stitched together into a physical-scale cosmic collage of nebulae and collapsing blue giants.",
            category = "Cosmic",
            vibe = "High-End Luxury",
            colorAccent = 0xFF8A2BE2,
            hasTimeTransitions = true,
            morningGradient = listOf(0xFF4B6CB7, 0xFF182848),
            noonGradient = listOf(0xFF00C6FF, 0xFF0072FF),
            sunsetGradient = listOf(0xFFF12711, 0xFFF5AF19),
            nightGradient = listOf(0xFF020024, 0xFF090979, 0xFF00d4ff)
        ),
        Mural(
            id = "mural_4",
            title = "Symphony of the Royal Peacock",
            artist = "Aarav Rawat",
            imageUrl = "https://images.unsplash.com/photo-1598128558393-70ff21433be0?auto=format&fit=crop&w=1200&q=80",
            description = "A majestic Indian peacock displaying its full feathers. Each feather includes miniature hand-painted filigree structures of ancient palaces.",
            category = "Mythological",
            vibe = "High-End Luxury",
            colorAccent = 0xFF008080,
            hasTimeTransitions = false
        ),
        Mural(
            id = "mural_5",
            title = "Rainforest Canopy Echoes",
            artist = "Elena Rostova",
            imageUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?auto=format&fit=crop&w=1200&q=80",
            description = "A sweeping panorama of a moisture-laden forest roof, blending organic moss tones with the creeping shadows of ancient redwoods.",
            category = "Nature",
            vibe = "Cozy Cabin",
            colorAccent = 0xFF2ECC71,
            hasTimeTransitions = true,
            morningGradient = listOf(0xFF134E5E, 0xFF71B280),
            noonGradient = listOf(0xFF56AB2F, 0xFFA8E063),
            sunsetGradient = listOf(0xFFFF9900, 0xFFFF5E62),
            nightGradient = listOf(0xFF11998E, 0xFF38EF7D)
        ),
        Mural(
            id = "mural_6",
            title = "Noir Cartel Lounge",
            artist = "Don Corleone Studio",
            imageUrl = "https://images.unsplash.com/photo-1517524206127-48bbd363f3d7?auto=format&fit=crop&w=1200&q=80",
            description = "High-contrast, moody mahogany woodwork, deep leather, and low backlights crafting the ultimate power aesthetic of quiet luxury.",
            category = "Aesthetics",
            vibe = "Mafia-Boss Aura",
            colorAccent = 0xFF1A1A1A,
            hasTimeTransitions = false
        )
    )
}
