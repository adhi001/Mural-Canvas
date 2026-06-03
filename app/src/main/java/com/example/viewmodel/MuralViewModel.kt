package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.annotation.ColorInt
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.*
import com.example.service.GeminiService
import com.example.service.MotifOutput
import com.example.util.WallpaperUtility
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface MotifUiState {
    object Idle : MotifUiState
    object Loading : MotifUiState
    data class Success(val output: MotifOutput) : MotifUiState
    data class Error(val message: String) : MotifUiState
}

sealed interface WallpaperApplyState {
    object Idle : WallpaperApplyState
    object Loading : WallpaperApplyState
    object Success : WallpaperApplyState
    data class Error(val message: String) : WallpaperApplyState
}

class MuralViewModel(
    application: Application,
    private val favoriteRepository: FavoriteMuralRepository
) : AndroidViewModel(application) {

    // --- State Observables ---

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory = _selectedCategory.asStateFlow()

    private val _selectedVibe = MutableStateFlow("All Vibes")
    val selectedVibe = _selectedVibe.asStateFlow()

    private val _selectedMural = MutableStateFlow<Mural?>(null)
    val selectedMural = _selectedMural.asStateFlow()

    // Real-time environments: time of day (0-23 hours)
    private val _simulatedHour = MutableStateFlow(18) // Default to 18:00 (Sunset) for dramatic lighting
    val simulatedHour = _simulatedHour.asStateFlow()

    // AI Motif Infusion Engine
    private val _motifUiState = MutableStateFlow<MotifUiState>(MotifUiState.Idle)
    val motifUiState = _motifUiState.asStateFlow()

    private val _wallpaperApplyState = MutableStateFlow<WallpaperApplyState>(WallpaperApplyState.Idle)
    val wallpaperApplyState = _wallpaperApplyState.asStateFlow()

    // Combine Room favorites and Seed data to display murals list
    val favorites: StateFlow<List<FavoriteMural>> = favoriteRepository.allFavorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredMurals: StateFlow<List<Mural>> = combine(
        _selectedCategory,
        _selectedVibe
    ) { category, vibe ->
        MuralSeedData.murals.filter { mural ->
            val matchCat = category == "All" || mural.category.equals(category, ignoreCase = true)
            val matchVibe = vibe == "All Vibes" || mural.vibe.equals(vibe, ignoreCase = true)
            matchCat && matchVibe
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MuralSeedData.murals)

    // --- Actions ---

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setVibe(vibe: String) {
        _selectedVibe.value = vibe
    }

    fun setSelectedMural(mural: Mural?) {
        _selectedMural.value = mural
        // Clear previous motif states when selecting a different mural
        _motifUiState.value = MotifUiState.Idle
    }

    fun setSimulatedHour(hour: Int) {
        _simulatedHour.value = hour % 24
    }

    fun isFavorite(muralId: String, callback: (Boolean) -> Unit) {
        viewModelScope.launch {
            callback(favoriteRepository.isFavorite(muralId))
        }
    }

    fun toggleFavorite(mural: Mural) {
        viewModelScope.launch {
            val alreadyFav = favoriteRepository.isFavorite(mural.id)
            if (alreadyFav) {
                favoriteRepository.delete(mural.id)
            } else {
                favoriteRepository.insert(
                    FavoriteMural(
                        id = mural.id,
                        title = mural.title,
                        artist = mural.artist,
                        imageUrl = mural.imageUrl,
                        category = mural.category,
                        vibe = mural.vibe
                    )
                )
            }
        }
    }

    // --- AI Style Infusion ---

    fun infuseArtMotif(baseConcept: String, motifStyle: String) {
        viewModelScope.launch {
            _motifUiState.value = MotifUiState.Loading
            GeminiService.infuseMotif(baseConcept, motifStyle)
                .onSuccess { output ->
                    _motifUiState.value = MotifUiState.Success(output)
                }
                .onFailure { error ->
                    _motifUiState.value = MotifUiState.Error(error.localizedMessage ?: "Failed to style motif")
                }
        }
    }

    fun clearMotif() {
        _motifUiState.value = MotifUiState.Idle
    }

    // --- Wallpaper Apply Logic ---

    fun applyWideWallpaper(imageUrl: String, panoramasCount: Int = 3) {
        viewModelScope.launch {
            _wallpaperApplyState.value = WallpaperApplyState.Loading
            
            // 1. Fetch image asynchronously using Coil
            val context = getApplication<Application>().applicationContext
            val imageLoader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(imageUrl)
                .allowHardware(false) // Required for getting writable bitmap
                .build()

            val result = imageLoader.execute(request)
            if (result is SuccessResult) {
                val bitmap = (result.drawable as BitmapDrawable).bitmap
                // 2. Pass bitmap to the parallax engine's wallpaper utility
                WallpaperUtility.setWideWallpaper(context, bitmap, panoramasCount)
                    .onSuccess {
                        _wallpaperApplyState.value = WallpaperApplyState.Success
                    }
                    .onFailure { error ->
                        _wallpaperApplyState.value = WallpaperApplyState.Error(error.localizedMessage ?: "Failed to apply wallpaper")
                    }
            } else {
                _wallpaperApplyState.value = WallpaperApplyState.Error("Failed to fetch mural image. Check your internet connection.")
            }
        }
    }

    fun applyWideWallpaperFromBitmap(bitmap: Bitmap, panoramasCount: Int = 3) {
        viewModelScope.launch {
            _wallpaperApplyState.value = WallpaperApplyState.Loading
            val context = getApplication<Application>().applicationContext
            WallpaperUtility.setWideWallpaper(context, bitmap, panoramasCount)
                .onSuccess {
                    _wallpaperApplyState.value = WallpaperApplyState.Success
                }
                .onFailure { error ->
                    _wallpaperApplyState.value = WallpaperApplyState.Error(error.localizedMessage ?: "Failed to apply custom wallpaper")
                }
        }
    }

    fun clearWallpaperApplyState() {
        _wallpaperApplyState.value = WallpaperApplyState.Idle
    }

    // Return the colors of the gradients based on simulated local clock
    fun getDynamicGradientForMural(mural: Mural): List<Color> {
        val hour = _simulatedHour.value
        return when {
            !mural.hasTimeTransitions -> listOf(Color(mural.colorAccent), Color(0xFF1E102F))
            hour in 5..9 -> mural.morningGradient.map { Color(it) } // Morning sunrise
            hour in 10..15 -> mural.noonGradient.map { Color(it) }   // Noon daylight
            hour in 16..19 -> mural.sunsetGradient.map { Color(it) } // Cozy sunset
            else -> mural.nightGradient.map { Color(it) }             // Midnight starry
        }
    }
}

class MuralViewModelFactory(
    private val application: Application,
    private val favoriteRepository: FavoriteMuralRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MuralViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MuralViewModel(application, favoriteRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
