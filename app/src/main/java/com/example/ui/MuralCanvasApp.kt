package com.example.ui

import android.Manifest
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint as AndroidPaint
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.FavoriteMural
import com.example.data.Mural
import com.example.data.MuralSeedData
import com.example.viewmodel.MotifUiState
import com.example.viewmodel.MuralViewModel
import com.example.viewmodel.WallpaperApplyState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuralCanvasApp(viewModel: MuralViewModel) {
    val selectedMural by viewModel.selectedMural.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf("Explore") }
    val context = LocalContext.current

    Scaffold(
        bottomBar = {
            if (selectedMural == null) {
                NavigationBar(
                    modifier = Modifier
                        .testTag("bottom_nav_bar")
                        .drawBehind {
                            // Top frosted glass boundary outline stroke
                            drawLine(
                                color = Color(0xFF49454F),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 1.dp.toPx()
                            )
                        },
                    containerColor = Color(0xFF1C1B1F),
                    tonalElevation = 8.dp
                ) {
                    val tabs = listOf(
                        Triple("Explore", Icons.Default.Explore, "Discover"),
                        Triple("Motif Engine", Icons.Default.AutoAwesome, "AI Gen"),
                        Triple("AR Scanner", Icons.Default.CenterFocusStrong, "Scanner"),
                        Triple("Favorites", Icons.Default.Favorite, "Profile")
                    )
                    tabs.forEach { (tabName, icon, label) ->
                        NavigationBarItem(
                            selected = currentTab == tabName,
                            onClick = { currentTab = tabName },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF1D192B),
                                selectedTextColor = Color.White,
                                indicatorColor = Color(0xFFE8DEF8),
                                unselectedIconColor = Color(0xFF938F99),
                                unselectedTextColor = Color(0xFF938F99)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0C))
                .drawBehind {
                    // Soft light ambient orbs for gorgeous frosted glass refraction look
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x2BD0BCFF), Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.15f),
                            radius = size.width * 0.95f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x24381E72), Color.Transparent),
                            center = Offset(size.width * 0.15f, size.height * 0.75f),
                            radius = size.width * 1.3f
                        )
                    )
                }
                .padding(innerPadding)
        ) {
            // Main content based on navigation tab
            when (currentTab) {
                "Explore" -> MuralExploreScreen(viewModel = viewModel)
                "Motif Engine" -> MotifEngineScreen(viewModel = viewModel)
                "AR Scanner" -> ARScannerScreen(viewModel = viewModel)
                "Favorites" -> FavoritesScreen(viewModel = viewModel)
            }

            // High-fidelity item detailed preview screen overlay
            selectedMural?.let { mural ->
                MuralDetailScreen(
                    mural = mural,
                    viewModel = viewModel,
                    onClose = { viewModel.setSelectedMural(null) }
                )
            }
        }
    }
}

// ---------------------------------------------------------
// Screen 1: Immersive Scrollable Mural Explorer Grid
// ---------------------------------------------------------
@Composable
fun MuralExploreScreen(viewModel: MuralViewModel) {
    val murals by viewModel.filteredMurals.collectAsStateWithLifecycle()
    val categories = MuralSeedData.categories
    val selectedCat by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedVibe by viewModel.selectedVibe.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp)
    ) {
        // App Identity Header as styled in the HTML specification
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "MuralCanvas",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif,
                    color = Color.White,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "ULTRA-WIDE PARALLAX",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD0BCFF),
                    letterSpacing = 2.sp
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF313033))
                    .border(1.dp, Color(0xFF49454F), CircleShape)
                    .clickable { /* Profile placeholder click */ },
                contentAlignment = Alignment.Center
            ) {
                // Outer circle / frame decoration from HTML specifications
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .border(2.dp, Color(0xFFD0BCFF), RoundedCornerShape(3.dp))
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Horizontal Category Row styled with rounded pills and glass boundaries
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { category ->
                val isSelected = selectedCat == category
                val displayName = when (category) {
                    "All" -> "All Auras"
                    "Dynamic" -> "Dynamic"
                    "AI Motif" -> "AI Motif"
                    "AR Scan" -> "AR Scan"
                    else -> category
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) Color(0xFFD0BCFF) else Color(0xFF313033))
                        .then(
                            if (isSelected) Modifier else Modifier.border(1.dp, Color(0xFF49454F), RoundedCornerShape(12.dp))
                        )
                        .clickable { viewModel.setCategory(category) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("category_chip_${category.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayName,
                        color = if (isSelected) Color(0xFF381E72) else Color(0xFFCAC4D0),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Aura & Vibe Filters Console - Premium Frosted Acrylic container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF1C1B1F), Color(0xFF26242B))
                    ),
                    RoundedCornerShape(16.dp)
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x26FFFFFF), Color(0x05FFFFFF))
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "✨",
                    fontSize = 14.sp
                )
                Text(
                    text = "Filter by Aura Energy:",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(MuralSeedData.vibes) { vibe ->
                    val isSelected = selectedVibe == vibe
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, if (isSelected) Color(0xFFD0BCFF) else Color(0x26FFFFFF), RoundedCornerShape(8.dp))
                            .background(if (isSelected) Color(0x22D0BCFF) else Color(0x12000000))
                            .clickable { viewModel.setVibe(vibe) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("vibe_filter_${vibe.replace(" ", "_").lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = vibe,
                            color = if (isSelected) Color(0xFFD0BCFF) else Color(0xFFCAC4D0),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Main Grid list representing Murals
        if (murals.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FilterFrames,
                        contentDescription = "Empty",
                        tint = Color.DarkGray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No matching murals found", color = Color.Gray, fontSize = 14.sp)
                    Text("Try changing your Aura filter or category", color = Color.DarkGray, fontSize = 12.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(murals) { mural ->
                    MuralGridItem(mural = mural, onClick = { viewModel.setSelectedMural(mural) })
                }
            }
        }
    }
}

@Composable
fun MuralGridItem(mural: Mural, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .clickable(onClick = onClick)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x4DFFFFFF), Color(0x0AFFFFFF))
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("mural_card_${mural.id}"),
        colors = CardDefaults.cardColors(containerColor = Color(0x1F2B2930)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Background image showcasing wide preview scaled
            AsyncImage(
                model = mural.imageUrl,
                contentDescription = mural.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Accent light flare indicator
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                            startY = 180f
                        )
                    )
            )

            // Category & Aura Tags inside item
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(mural.vibe, color = Color(0xFFD0BCFF), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }

            // Info box at bottom
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = mural.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "By ${mural.artist}",
                    color = Color(0xFFB0B0C0),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}

// ---------------------------------------------------------
// Screen 2: Wallpaper Detail Screen (Houses Parallax Swipe & Time-scubbing)
// ---------------------------------------------------------
@Composable
fun MuralDetailScreen(
    mural: Mural,
    viewModel: MuralViewModel,
    onClose: () -> Unit
) {
    var isFavorite by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val simulatedHour by viewModel.simulatedHour.collectAsStateWithLifecycle()
    val gradColors = viewModel.getDynamicGradientForMural(mural)
    val wallpaperApplyState by viewModel.wallpaperApplyState.collectAsStateWithLifecycle()

    // 🆕 Infinite Parallax Swiper internal drag state.
    // Simulates sliding across 3 home screens. Canvas size is wider than simulated phone screen.
    var dragOffset by remember { mutableStateOf(0f) }
    val maxDragWidth = 600f // Scroll distance in pixels

    // Weather particles simulation
    var rainEnabled by remember { mutableStateOf(false) }

    LaunchedEffect(mural.id) {
        viewModel.isFavorite(mural.id) { isFavorite = it }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0C))
            .clickable(enabled = false) {} // block parent click
    ) {
        
        // 1. DYNAMIC WATERFALL GRADIENT CANVAS (Time-Synced Atmosphere Background)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = gradColors
                        )
                    )
                }
        )

        // Weather Simulator Rain Overlay Drawing
        if (rainEnabled) {
            val infiniteTransition = rememberInfiniteTransition()
            val rainOffset by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1000f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1500, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val lineLength = 25f
                val strokeWidth = 2f
                val paintColor = Color.White.copy(alpha = 0.35f)
                
                // Draw multiple rain lines falling diagonally
                for (i in 0..15) {
                    val x = (i * (size.width / 15) + rainOffset * 0.2f) % size.width
                    val y = (rainOffset + i * 80) % size.height
                    drawLine(
                        color = paintColor,
                        start = Offset(x, y),
                        end = Offset(x - 5f, y + lineLength),
                        strokeWidth = strokeWidth
                    )
                }
            }
        }

        // Scrolling content sheet
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
        ) {
            // Header Action Buttons Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        .testTag("detail_back_button")
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }

                Text(
                    text = mural.category.uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    letterSpacing = 2.sp,
                    modifier = Modifier
                        .background(Color(mural.colorAccent).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Rain Weather Toggle
                    IconButton(
                        onClick = { rainEnabled = !rainEnabled },
                        modifier = Modifier
                            .background(if (rainEnabled) Color(0xFFD0BCFF).copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.5f), CircleShape)
                            .border(1.dp, Color(0x33FFFFFF), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (rainEnabled) Icons.Default.WaterDrop else Icons.Default.Umbrella,
                            contentDescription = "Rain Simulator",
                            tint = if (rainEnabled) Color(0xFFD0BCFF) else Color.White
                        )
                    }

                    // Toggle Favorite
                    IconButton(
                        onClick = {
                            viewModel.toggleFavorite(mural)
                            isFavorite = !isFavorite
                            Toast.makeText(context, if (isFavorite) "Saved to favorites!" else "Removed from favorites", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            .border(1.dp, Color(0x33FFFFFF), CircleShape)
                            .testTag("detail_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color.Red else Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 🎨 INTERACTIVE PARALLAX ENGINE SIMULATION LAB
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Infinite Parallax Panorama Previews",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )
                Text(
                    text = "Drag or swipe below to experience the continuous wide panning effect across multi-home screens.",
                    color = Color(0xFFB0B0C0),
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(12.dp))

                // The Frame: Emulating 3 Mobile Homescreen Spans with scrolling parallax
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                dragOffset = (dragOffset + dragAmount).coerceIn(-maxDragWidth, 0f)
                            }
                        }
                ) {
                    
                    // Parallax Wallpaper layer - pans as user drags horizontally
                    AsyncImage(
                        model = mural.imageUrl,
                        contentDescription = "Parallax wide canvas",
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(850.dp) // wide format
                            .offset { IntOffset((dragOffset * 0.45f).roundToInt(), 0) },
                        contentScale = ContentScale.FillHeight
                    )

                    // Emulate screen boundaries guide markers
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.15f)),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        repeat(2) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.5.dp)
                                    .background(Color.White.copy(alpha = 0.25f))
                            )
                        }
                    }

                    // Mobile Mock Overlays indicators
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "SCREEN 1",
                            color = if (dragOffset > -150f) Color(0xFFD0BCFF) else Color.White.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp,
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                        Text(
                            text = "SCREEN 2",
                            color = if (dragOffset <= -150f && dragOffset >= -400f) Color(0xFFD0BCFF) else Color.White.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                        Text(
                            text = "SCREEN 3",
                            color = if (dragOffset < -400f) Color(0xFFD0BCFF) else Color.White.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp,
                            modifier = Modifier.align(Alignment.TopEnd)
                        )

                        // Visual guidance arrow
                        Row(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.SwapHorizontalCircle, contentDescription = "drag indicator", tint = Color(0xFFD0BCFF), modifier = Modifier.size(16.dp))
                            Text("DRAG HORIZONTALLY TO PAN", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Information Card Box containing name, artist and description
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(Color(0xFF2B2930), RoundedCornerShape(16.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0x33FFFFFF), Color(0x05FFFFFF))
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(16.dp)
            ) {
                Text(
                    text = mural.title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Created by ${mural.artist}",
                    color = Color(0xFFD0BCFF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Divider(modifier = Modifier.padding(vertical = 12.dp), color = Color.Gray.copy(alpha = 0.2f))

                Text(
                    text = mural.description,
                    color = Color(0xFFDFDFE7),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Vibe Indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0x11FFFFFF), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Icon(Icons.Default.GeneratingTokens, contentDescription = "vibe", tint = Color(0xFFD0BCFF), modifier = Modifier.size(16.dp))
                    Text(
                        text = "VIBE AURA: ${mural.vibe.uppercase()}",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ⌚ TIME-SYNCED DYNAMIC PREVIEW scrub console
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(Color(0xFF1C1B1F), RoundedCornerShape(16.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0x33FFFFFF), Color(0x05FFFFFF))
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = "time sync", tint = Color(0xFFD0BCFF))
                        Text("Time-Synced Environments", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }

                    // Simulated Clock Time text
                    Text(
                        text = String.format("%02d:00 hrs", simulatedHour),
                        color = Color(0xFFD0BCFF),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "Drag the environmental clock to see this wide mural smoothly shift lighting transitions (Morning -> Noon -> Sunset -> Midnight).",
                    color = Color(0xFFB0B0C0),
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // The slider to control simulated hour
                Slider(
                    value = simulatedHour.toFloat(),
                    onValueChange = { viewModel.setSimulatedHour(it.toInt()) },
                    valueRange = 0f..23f,
                    steps = 24,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFD0BCFF),
                        activeTrackColor = Color(0xFFD0BCFF),
                        inactiveTrackColor = Color.DarkGray
                    ),
                    modifier = Modifier.testTag("time_scrubber")
                )

                // Quick presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { viewModel.setSimulatedHour(8) }) { Text("Dawn (8 AM)", color = Color.White, fontSize = 10.sp) }
                    TextButton(onClick = { viewModel.setSimulatedHour(13) }) { Text("Noon (1 PM)", color = Color.White, fontSize = 10.sp) }
                    TextButton(onClick = { viewModel.setSimulatedHour(18) }) { Text("Sunset (6 PM)", color = Color.White, fontSize = 10.sp) }
                    TextButton(onClick = { viewModel.setSimulatedHour(22) }) { Text("Midnight", color = Color.White, fontSize = 10.sp) }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 🗳️ APPLY DEVICE WALLPAPER ACTION BUTTON
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.applyWideWallpaper(mural.imageUrl, 3)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("set_wallpaper_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0BCFF)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (wallpaperApplyState is WallpaperApplyState.Loading) {
                        CircularProgressIndicator(color = Color(0xFF381E72), modifier = Modifier.size(24.dp))
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Wallpaper, contentDescription = "apply", tint = Color(0xFF381E72))
                            Text("SET MULTI-SCREEN WALLPAPER", color = Color(0xFF381E72), fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 0.5.sp)
                        }
                    }
                }
            }

            // Wallpaper setter outcome messaging
            when (wallpaperApplyState) {
                is WallpaperApplyState.Success -> {
                    Toast.makeText(context, "Succeeded! Go to your Launcher to scroll through your new ultra-wide mural!", Toast.LENGTH_LONG).show()
                    viewModel.clearWallpaperApplyState()
                }
                is WallpaperApplyState.Error -> {
                    val errMsg = (wallpaperApplyState as WallpaperApplyState.Error).message
                    Text(
                        text = "Set failed: $errMsg",
                        color = Color.Red,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
                else -> {}
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// ---------------------------------------------------------
// Screen 3: Motif Engine Screen (Converts prompts into style infused murals)
// ---------------------------------------------------------
@Composable
fun MotifEngineScreen(viewModel: MuralViewModel) {
    var promptInput by remember { mutableStateOf("") }
    var selectedMotifIndex by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val motifUiState by viewModel.motifUiState.collectAsStateWithLifecycle()

    val motifs = listOf(
        Pair("🐉 Crimson Dragon", "Crimson Dragon Embroidery"),
        Pair("🦚 Royal Peacock", "Royal Indian Peacock Motif"),
        Pair("⚜️ Art Deco Gold", "Art Deco Gold Filigree"),
        Pair("🌌 Cosmic Nebula", "Celestial Nebula Oil Paint")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "AI Style Infusion",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            letterSpacing = (-0.5).sp
        )
        Text(
            text = "MOTIF ENGINE COGNITION",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFD0BCFF),
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Prompt Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x33FFFFFF), Color(0x05FFFFFF))
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .testTag("motif_prompt_card"),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2930)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("1. Enter photograph details or concept:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = { Text("e.g., A quiet forest under morning lighting, stylized and expanded...", color = Color.Gray, fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("motif_prompt_input_field"),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFD0BCFF),
                        unfocusedBorderColor = Color(0xFF49454F)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Motif Style Select
        Text("2. Choose ancient art style motif infusion:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            motifs.forEachIndexed { index, motif ->
                val isSelected = selectedMotifIndex == index
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            1.dp,
                            if (isSelected) Color(0xFFD0BCFF) else Color(0xFF49454F),
                            RoundedCornerShape(12.dp)
                        )
                        .background(if (isSelected) Color(0x33D0BCFF) else Color(0xFF1C1B1F))
                        .clickable { selectedMotifIndex = index }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = motif.first,
                        color = if (isSelected) Color(0xFFD0BCFF) else Color(0xFFCAC4D0),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Process Action button
        Button(
            onClick = {
                if (promptInput.isBlank()) {
                    Toast.makeText(context, "Please write a concept input first!", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.infuseArtMotif(promptInput, motifs[selectedMotifIndex].second)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("infuse_motif_action_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0BCFF)),
            shape = RoundedCornerShape(16.dp)
        ) {
            if (motifUiState is MotifUiState.Loading) {
                CircularProgressIndicator(color = Color(0xFF381E72), modifier = Modifier.size(20.dp))
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.FlashOn, contentDescription = "Generative fill", tint = Color(0xFF381E72))
                    Text("INFUSE & COMBINE STYLE", color = Color(0xFF381E72), fontWeight = FontWeight.Black)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Outcome Section
        AnimatedVisibility(
            visible = motifUiState != MotifUiState.Idle,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            when (val state = motifUiState) {
                is MotifUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1C1B1F), RoundedCornerShape(16.dp))
                            .border(1.dp, Color(0xFF49454F), RoundedCornerShape(16.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LinearProgressIndicator(color = Color(0xFFD0BCFF), trackColor = Color.DarkGray, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Drafting ultra-wide grid layers...", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Applying model ${motifs[selectedMotifIndex].first} rules securely...", color = Color.Gray, fontSize = 11.sp)
                    }
                }
                is MotifUiState.Success -> {
                    val out = state.output
                    // Convert colors to format we can render
                    val colors = out.customGradColors.map { 
                        try {
                            Color(android.graphics.Color.parseColor(it))
                        } catch (e: Exception) {
                            Color(0xFF021B1E)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF2B2930), RoundedCornerShape(16.dp))
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0x33FFFFFF), Color(0x05FFFFFF))
                                ),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Text("AI GENERATED HORIZON MURAL", color = Color(0xFFD0BCFF), fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(out.muralTitle, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        
                        Spacer(modifier = Modifier.height(12.dp))

                        // Visual simulated canvas output
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.horizontalGradient(colors)
                                )
                                .border(1.dp, Color(0xFF49454F), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            // Render aesthetic vector guidelines to show detail
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.15f),
                                    start = Offset(0f, size.height/2),
                                    end = Offset(size.width, size.height/2),
                                    strokeWidth = 1f
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.25f),
                                    radius = 40f,
                                    center = Offset(size.width * 0.5f, size.height * 0.5f)
                                )
                                drawCircle(
                                    color = Color(android.graphics.Color.parseColor(out.dominantColorHex)).copy(alpha = 0.4f),
                                    radius = 28f,
                                    center = Offset(size.width * 0.5f, size.height * 0.5f)
                                )
                            }
                            Text(
                                "32:9 MOTIF CANVAS SPAN",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = out.visualDescription,
                            color = Color(0xFFDFDFE7),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "💡 Dynamic transition: ${out.timeTransitionAdvice}",
                            color = Color(0xFFD0BCFF),
                            fontSize = 10.sp,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Trigger apply directly from the simulated Bitmap
                        Button(
                            onClick = {
                                // Create a real physical representation of the simulated canvas to save/apply
                                val width = 2400
                                val height = 1200
                                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                val canvas = Canvas(bmp)
                                val paint = AndroidPaint()
                                
                                val grad = android.graphics.LinearGradient(
                                    0f, 0f, width.toFloat(), 0f,
                                    out.customGradColors.map { android.graphics.Color.parseColor(it) }.toIntArray(),
                                    null,
                                    android.graphics.Shader.TileMode.CLAMP
                                )
                                paint.shader = grad
                                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                                
                                // Draw sun/circle details
                                paint.shader = null
                                paint.color = android.graphics.Color.parseColor(out.dominantColorHex)
                                paint.alpha = 180
                                canvas.drawCircle(width * 0.5f, height * 0.5f, 150f, paint)

                                viewModel.applyWideWallpaperFromBitmap(bmp, 3)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                        ) {
                            Text("APPLY TO DEVICE HOME SCREEN", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                is MotifUiState.Error -> {
                    Text(
                        text = state.message,
                        color = Color.Red,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                else -> {}
            }
        }
    }
}

// ---------------------------------------------------------
// Screen 4: AR Scanner (Camera with simulated mural edge bounds)
// ---------------------------------------------------------
@Composable
fun ARScannerScreen(viewModel: MuralViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember { mutableStateOf(false) }
    var scanStatus by remember { mutableStateOf("IDLE") } // IDLE, SCANNING, REMOVING_GLARE, generatively outpainting, FINISHED
    val scanProgress = remember { Animatable(0f) }

    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted -> hasCameraPermission = isGranted }
    )

    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "AR Wall Scanner",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            letterSpacing = (-0.5).sp
        )
        Text(
            text = "SURFACE SPATIAL DE-WARPING",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFD0BCFF),
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Viewfinder aspect ratio frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
                .border(1.5.dp, Color(0xFF49454F), RoundedCornerShape(16.dp))
        ) {
            if (hasCameraPermission) {
                // Instantiates standard android camera stream
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = androidx.camera.core.Preview.Builder().build()
                            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                            preview.setSurfaceProvider(previewView.surfaceProvider)
                            try {
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Placeholder if simulation
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1C1B1F)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Cam", tint = Color.Gray, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Grant Camera permission to unlock real viewfinder stream", color = Color(0xFFCAC4D0), fontSize = 11.sp, textAlign = TextAlign.Center)
                    }
                }
            }

            // Beautiful futuristic AR targeting corner overlays
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 40f
                val cornerLength = 60f
                val stroke = 4f
                val strokeCol = if (scanStatus != "IDLE") Color(0xFFD0BCFF) else Color(0x80FFFFFF)

                // Top left
                drawLine(strokeCol, Offset(pad, pad), Offset(pad + cornerLength, pad), strokeWidth = stroke)
                drawLine(strokeCol, Offset(pad, pad), Offset(pad, pad + cornerLength), strokeWidth = stroke)

                // Top right
                drawLine(strokeCol, Offset(size.width - pad, pad), Offset(size.width - pad - cornerLength, pad), strokeWidth = stroke)
                drawLine(strokeCol, Offset(size.width - pad, pad), Offset(size.width - pad, pad + cornerLength), strokeWidth = stroke)

                // Bottom left
                drawLine(strokeCol, Offset(pad, size.height - pad), Offset(pad + cornerLength, size.height - pad), strokeWidth = stroke)
                drawLine(strokeCol, Offset(pad, size.height - pad), Offset(pad, size.height - pad - cornerLength), strokeWidth = stroke)

                // Bottom right
                drawLine(strokeCol, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - cornerLength, size.height - pad), strokeWidth = stroke)
                drawLine(strokeCol, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - cornerLength), strokeWidth = stroke)

                // Grid isometric line markers if scanning
                if (scanStatus != "IDLE" && scanStatus != "FINISHED") {
                    drawLine(Color(0xFFD0BCFF).copy(alpha = 0.35f), Offset(0f, size.height/3), Offset(size.width, size.height/3), strokeWidth = 1f)
                    drawLine(Color(0xFFD0BCFF).copy(alpha = 0.35f), Offset(0f, size.height*2/3), Offset(size.width, size.height*2/3), strokeWidth = 1f)
                }
            }

            // Red vertical scan laser sweep animation
            if (scanStatus != "IDLE" && scanStatus != "FINISHED") {
                val laserTransition = rememberInfiniteTransition()
                val laserY by laserTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 320f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .offset { IntOffset(0, (laserY * density).roundToInt()) }
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color(0xFFD0BCFF), Color.Transparent)
                            )
                        )
                )
            }

            // AR Scan target text
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (scanStatus == "FINISHED") Color.Gray else Color.Red))
                Text(
                    text = when (scanStatus) {
                        "IDLE" -> "ALIGN WALL ART IN RECTANGLE"
                        "SCANNING" -> "PERSPECTIVE DE-WARPING..."
                        "REMOVING_GLARE" -> "GLARE REDUCTION FILTERS..."
                        "OUTPAINTING" -> "GENERATIVE OUTPAINTING FILL..."
                        else -> "SCAN CALIBRATION FINISHED!"
                    },
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Trigger Button or progress displays
        if (scanStatus == "IDLE") {
            Button(
                onClick = {
                    scope.launch {
                        scanStatus = "SCANNING"
                        scanProgress.animateTo(0.3f, tween(1500))
                        scanStatus = "REMOVING_GLARE"
                        scanProgress.animateTo(0.6f, tween(1500))
                        scanStatus = "OUTPAINTING"
                        scanProgress.animateTo(1.0f, tween(2000))
                        scanStatus = "FINISHED"
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("ar_scan_action_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0BCFF)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan icon", tint = Color(0xFF381E72))
                    Text("CAPTURE PHYSICAL MURAL", color = Color(0xFF381E72), fontWeight = FontWeight.Black)
                }
            }
        } else if (scanStatus != "FINISHED") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1C1B1F), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFF49454F), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                LinearProgressIndicator(
                    progress = scanProgress.value,
                    color = Color(0xFFD0BCFF),
                    trackColor = Color.DarkGray,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "De-warping coordinates, flattening perspective warp, and outpainting missing borders. Please hold still...",
                    color = Color(0xFFCAC4D0),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        } else {
            // FINISHED output panorama card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2B2930), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFFD0BCFF).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("SCANNER GENERATIVE OUTPAINTING OUTPUT", color = Color(0xFFD0BCFF), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    IconButton(
                        onClick = { scanStatus = "IDLE"; scope.launch { scanProgress.snapTo(0f) } },
                        modifier = Modifier.size(20.dp)
                    ) { Icon(Icons.Default.Refresh, contentDescription = "reset", tint = Color.White) }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Beautiful wide result simulated canvas drawing deep cyber forest elements
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF021B1E), Color(0xFF05445E), Color(0xFF75E6DA))
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Drawing geometric trees simulating outpainting fill
                        val w = size.width
                        val h = size.height
                        for (i in 0..6) {
                            val xPos = i * (w/6)
                            drawLine(Color.White.copy(alpha = 0.35f), Offset(xPos, h), Offset(xPos, h - 80f), strokeWidth = 2f)
                            drawCircle(Color(0xFF75E6DA).copy(alpha = 0.25f), radius = 25f, center = Offset(xPos, h - 80f))
                        }
                    }
                    Text(
                        "FLATTENED & GENERATED 32:9 HORIZON",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "A physical brick wall street-art photograph successfully flattened into an ultra-wide clean digital wallpaper canvas, using edge generative-fill logic.",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        // Create and set wallpaper
                        val width = 2400
                        val height = 1200
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        val paint = AndroidPaint()
                        val colors = intArrayOf(0xFF021B1E.toInt(), 0xFF05445E.toInt(), 0xFF75E6DA.toInt())
                        
                        paint.shader = android.graphics.LinearGradient(
                             0f, 0f, width.toFloat(), 0f,
                             colors, null, android.graphics.Shader.TileMode.CLAMP
                        )
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                        
                        viewModel.applyWideWallpaperFromBitmap(bmp, 3)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0BCFF)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("SET SCANNED WALLPAPER FLAT", color = Color(0xFF381E72), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ---------------------------------------------------------
// Screen 5: Favorites Screen list from Room
// ---------------------------------------------------------
@Composable
fun FavoritesScreen(viewModel: MuralViewModel) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Column {
            Text(
                text = "Saved Horizons",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "PERSONAL CANVAS INDEX",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD0BCFF),
                letterSpacing = 1.5.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (favorites.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FavoriteBorder, contentDescription = "Empty fav", tint = Color.DarkGray, modifier = Modifier.size(60.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Your favorites is currently empty", color = Color.Gray, fontSize = 13.sp)
                    Text("Tap the heart icon on any wide mural detail view.", color = Color.DarkGray, fontSize = 11.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(favorites) { fav ->
                    // Map favorite to standard mural for clicking directly
                    val mappedMural = MuralSeedData.murals.find { it.id == fav.id } ?: Mural(
                        id = fav.id,
                        title = fav.title,
                        artist = fav.artist,
                        imageUrl = fav.imageUrl,
                        description = "Saved favorite wide canvas tapestry.",
                        category = fav.category,
                        vibe = fav.vibe,
                        colorAccent = 0xFF00FFCC
                    )
                    MuralGridItem(mural = mappedMural, onClick = { viewModel.setSelectedMural(mappedMural) })
                }
            }
        }
    }
}
