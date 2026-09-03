
package com.example.alphaplayer.ui.screens.auth

import android.app.Activity
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.navigation.NavHostController
import com.example.alphaplayer.R
import com.example.alphaplayer.data.repository.M3URepository
import com.example.alphaplayer.ui.navigation.MyNavRoutes
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SplashAutoScaledBox(
    targetDesignWidthDp: Float = 390f,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val currentWidthDp = maxWidth.value
        if (currentWidthDp > 0) {
            val scaleFactor = currentWidthDp / targetDesignWidthDp
            val currentDensity = LocalDensity.current

            val customDensity = Density(
                density = currentDensity.density * scaleFactor,
                fontScale = currentDensity.fontScale
            )

            CompositionLocalProvider(LocalDensity provides customDensity) {
                content()
            }
        } else {
            content()
        }
    }
}

@Composable
fun SplashScreen(
    navController: NavHostController
) {
    val repository = M3URepository()
    var startAnimation by remember { mutableStateOf(false) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    LaunchedEffect(Unit) {
        startAnimation = true

        // 1. BACKGROUND DATA PRELOAD (Non-blocking: Yeh background mein silently load hota rahega)
        launch(Dispatchers.IO) {
            try {
                val firestore = FirebaseFirestore.getInstance()
                val playlistDoc = firestore.collection("settings").document("playlist").get().await()
                val moviesDoc = firestore.collection("settings").document("movies").get().await()

                val homeUrl = playlistDoc.getString("playlistUrl")
                val moviesUrl = moviesDoc.getString("url")

                if (!homeUrl.isNullOrEmpty()) {
                    repository.preloadPlaylist(homeUrl)
                }
                if (!moviesUrl.isNullOrEmpty()) {
                    repository.preloadPlaylist(moviesUrl)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 2. AUTH & EMAIL VERIFICATION CHECK WITH TIMEOUT
        val targetRoute = withTimeoutOrNull(4000L.milliseconds) {
            val currentUser = FirebaseAuth.getInstance().currentUser
            if (currentUser != null) {
                try {
                    currentUser.reload().await()
                    if (currentUser.isEmailVerified) {
                        MyNavRoutes.HomeScreen
                    } else {
                        FirebaseAuth.getInstance().signOut()
                        MyNavRoutes.LoginScreen
                    }
                } catch (e: Exception) {
                    MyNavRoutes.LoginScreen
                }
            } else {
                MyNavRoutes.LoginScreen
            }
        } ?: MyNavRoutes.LoginScreen // Agar timeout ho jaye toh safe side login screen par bhej dein

        navController.navigate(targetRoute) {
            popUpTo(MyNavRoutes.SplashScreen) {
                inclusive = true
            }
            launchSingleTop = true
        }
    }

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF000000),
            Color(0xFF0B0B0B),
            Color(0xFF140303)
        )
    )

    SplashAutoScaledBox {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush = backgroundBrush),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(24.dp)
            ) {
                AnimatedVisibility(
                    visible = startAnimation,
                    enter = scaleIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) + fadeIn(animationSpec = tween(1000))
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .shadow(elevation = 32.dp, shape = RoundedCornerShape(32.dp), spotColor = Color(0xFFE50914))
                            .clip(RoundedCornerShape(32.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF1F1F1F),
                                        Color(0xFF0D0D0D)
                                    )
                                )
                            )
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFFE50914), Color.Transparent, Color(0xFF831010))
                                ),
                                shape = RoundedCornerShape(32.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.alpha),
                            contentDescription = "App Logo",
                            modifier = Modifier
                                .size(75.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(36.dp))

                AnimatedVisibility(
                    visible = startAnimation,
                    enter = slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = tween(1000, delayMillis = 200)
                    ) + fadeIn(animationSpec = tween(1000, delayMillis = 200))
                ) {
                    Text(
                        text = "Alpha Player",
                        color = Color.White,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.8.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedVisibility(
                    visible = startAnimation,
                    enter = fadeIn(animationSpec = tween(1000, delayMillis = 400))
                ) {
                    Text(
                        text = "Movies • Web Series • Entertainment",
                        color = Color(0xFFB3B3B3),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 52.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                AnimatedVisibility(
                    visible = startAnimation,
                    enter = fadeIn(animationSpec = tween(1000, delayMillis = 600))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color(0xFFE50914),
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Loading Streams & Content",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}