//import androidx.compose.animation.core.*
//import androidx.compose.foundation.Image
//import androidx.compose.foundation.background
//import androidx.compose.foundation.layout.*
//import androidx.compose.runtime.*
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.draw.alpha
//import androidx.compose.ui.draw.blur
//import androidx.compose.ui.graphics.Brush
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.layout.ContentScale
//import androidx.compose.ui.res.painterResource
//import androidx.compose.ui.unit.dp
//
//@Composable
//fun CinematicMovingBackground() {
//    // Infinite transition for smooth vertical scrolling effect
//    val infiniteTransition = rememberInfiniteTransition(label = "PosterScroll")
//
//    val offsetY by infiniteTransition.animateFloat(
//        initialValue = 0f,
//        targetValue = -1000f, // Scroll distance
//        animationSpec = infiniteRepeatable(
//            animation = tween(20000, easing = LinearEasing), // Speed control (20 seconds for full loop)
//            repeatMode = RepeatMode.Restart
//        ),
//        label = "ScrollOffset"
//    )
//
//    Box(
//        modifier = Modifier
//            .fillMaxSize()
//            .background(Color(0xFF0B0B0E))
//    ) {
//        // Moving Posters Columns (Aap yahan multiple columns ya apne posters ki list laga sakte hain)
//        Row(
//            modifier = Modifier
//                .fillMaxSize()
//                .offset(y = offsetY.dp)
//                .alpha(0.35f) // Background ko thoda subtle/dim rakhne ke liye taaki login form clear dikhe
//                .blur(2.dp),   // Cinematic depth ke liye halka blur
//            horizontalArrangement = Arrangement.SpaceEvenly
//        ) {
//            // Column 1
//            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
//                // Apne drawable posters yahan repeat karein
//                Image(painter = painterResource(id = R.drawable.movie_posters_bg), contentDescription = null, modifier = Modifier.width(200.dp), contentScale = ContentScale.Crop)
//                Image(painter = painterResource(id = R.drawable.movie_posters_bg), contentDescription = null, modifier = Modifier.width(200.dp), contentScale = ContentScale.Crop)
//            }
//            // Column 2 (Thoda offset ya alag posters ke sath)
//            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.offset(y = (-200).dp)) {
//                Image(painter = painterResource(id = R.drawable.movie_posters_bg), contentDescription = null, modifier = Modifier.width(200.dp), contentScale = ContentScale.Crop)
//                Image(painter = painterResource(id = R.drawable.movie_posters_bg), contentDescription = null, modifier = Modifier.width(200.dp), contentScale = ContentScale.Crop)
//            }
//        }
//
//        // Dark Gradient Overlay taaki background dark rahe aur login card pop-out ho
//        Box(
//            modifier = Modifier
//                .fillMaxSize()
//                .background(
//                    Brush.verticalGradient(
//                        colors = listOf(
//                            Color(0xFF0B0B0E).copy(alpha = 0.75f),
//                            Color(0xFF0B0B0E).copy(alpha = 0.90f),
//                            Color(0xFF0B0B0E)
//                        )
//                    )
//                )
//        )
//    }
//}