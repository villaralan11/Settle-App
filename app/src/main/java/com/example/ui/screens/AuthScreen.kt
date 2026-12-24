package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.TaskPriority
import com.example.data.ThemeMode
import com.example.ui.components.SettlePhysics
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.springClickable
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.LocalFichasPalette

private const val TOTAL_STEPS = 4

@Composable
fun AuthScreen(
    preferredName: String,
    themeMode: ThemeMode,
    defaultPriority: TaskPriority,
    onNameChange: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDefaultPriorityChange: (TaskPriority) -> Unit,
    onAuthSuccess: () -> Unit,
    initialStep: Int = 0,
    enableAutoSignIn: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val credentialManager = remember(context, enableAutoSignIn) {
        if (enableAutoSignIn) CredentialManager.create(context) else null
    }

    var currentStep by remember { mutableIntStateOf(initialStep.coerceIn(0, TOTAL_STEPS - 1)) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val palette = LocalFichasPalette.current
    val welcomeBackground = if (palette.isDark) Color(0xFF0E1117) else Color(0xFFF7F7F4)
    val animatedBackground by animateColorAsState(
        targetValue = if (currentStep == 0) welcomeBackground else MaterialTheme.colorScheme.background,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "onboarding_bg"
    )

    if (enableAutoSignIn && credentialManager != null) {
        LaunchedEffect(Unit) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    BackHandler(enabled = currentStep > 0) {
        currentStep = (currentStep - 1).coerceAtLeast(0)
    }

    val subtleGlow = if (palette.isDark) Color(0x14FFFFFF) else Color(0x33FFFFFF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedBackground)
            .drawBehind {
                if (currentStep == 0) {
                    val isDark = palette.isDark
                    // Diffused pastel aura behind the tilted card stack
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (isDark) Color(0x363AC17C) else Color(0x307EE2B8),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.68f, size.height * 0.24f),
                            radius = size.width * 0.62f
                        ),
                        center = Offset(size.width * 0.68f, size.height * 0.24f),
                        radius = size.width * 0.62f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (isDark) Color(0x304D6FE3) else Color(0x2899C5FF),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.36f, size.height * 0.16f),
                            radius = size.width * 0.56f
                        ),
                        center = Offset(size.width * 0.36f, size.height * 0.16f),
                        radius = size.width * 0.56f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (isDark) Color(0x267A51B5) else Color(0x24E7C9F8),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.28f, size.height * 0.36f),
                            radius = size.width * 0.52f
                        ),
                        center = Offset(size.width * 0.28f, size.height * 0.36f),
                        radius = size.width * 0.52f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (isDark) Color(0x2434A79A) else Color(0x249EEBE0),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.72f, size.height * 0.38f),
                            radius = size.width * 0.48f
                        ),
                        center = Offset(size.width * 0.72f, size.height * 0.38f),
                        radius = size.width * 0.48f
                    )
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(subtleGlow, Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.34f),
                            radius = size.width * 0.72f
                        ),
                        radius = size.width * 0.72f,
                        center = Offset(size.width * 0.5f, size.height * 0.34f)
                    )
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            // Hide top chrome on Welcome step for an open, distraction-free hero layout
            AnimatedVisibility(
                visible = currentStep > 0,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(140))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp)
                ) {
                    IconButton(
                        onClick = { currentStep -= 1 },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .testTag("onboarding_back_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .liquidGlassSurface(CircleShape, elevation = 0.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.1).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        CapsulePageControl(
                            totalSteps = TOTAL_STEPS,
                            currentStep = currentStep
                        )
                    }

                    if (currentStep == 1) {
                        TextButton(
                            onClick = { currentStep = 2 },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .testTag("onboarding_skip_name_button")
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(180)))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "onboarding_steps"
            ) { step ->
                when (step) {
                    0 -> WelcomeHookStep(
                        onGetStarted = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentStep = 1
                        },
                        onAlreadyHaveAccount = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentStep = 3
                        }
                    )

                    1 -> NameStep(
                        name = preferredName,
                        onNameChange = onNameChange,
                        onContinue = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentStep = 2
                        }
                    )

                    2 -> ThemeStep(
                        themeMode = themeMode,
                        onSelectTheme = { mode ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onThemeModeChange(mode)
                        },
                        onContinue = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentStep = 3
                        }
                    )

                    else -> GoogleSignInStep(
                        preferredName = preferredName,
                        themeMode = themeMode,
                        isLoading = isLoading,
                        errorMessage = errorMessage,
                        onSignInClick = {
                            val cm = credentialManager ?: return@GoogleSignInStep
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = cm,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeHookStep(
    onGetStarted: () -> Unit,
    onAlreadyHaveAccount: () -> Unit
) {
    val palette = LocalFichasPalette.current
    val headlineColor = if (palette.isDark) Color(0xFFFFFFFF) else Color(0xFF15181E)
    val subtitleColor = if (palette.isDark) Color(0xFF9BA2AE) else Color(0xFF5E6470)
    val ctaContainer = if (palette.isDark) Color(0xFFFFFFFF) else Color(0xFF14161A)
    val ctaContent = if (palette.isDark) Color(0xFF14161A) else Color(0xFFFFFFFF)
    val secondaryLinkColor = if (palette.isDark) Color(0xFF8C93A0) else Color(0xFF636973)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.weight(0.65f))
        Spacer(modifier = Modifier.height(16.dp))

        WelcomeFloatingCardStack(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
        )

        Spacer(modifier = Modifier.weight(0.85f))
        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(index = 3, key = "welcome_title", offsetYDp = 14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = stringResource(R.string.auth_title_line_1),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 42.sp,
                    lineHeight = 45.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.4).sp
                ),
                color = headlineColor
            )
            Column(
                modifier = Modifier.width(IntrinsicSize.Max),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = stringResource(R.string.auth_title_line_2),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 42.sp,
                        lineHeight = 45.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.4).sp
                    ),
                    color = headlineColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                ) {
                    val strokeW = 3.8.dp.toPx()
                    val path = Path().apply {
                        moveTo(strokeW * 0.5f, size.height * 0.72f)
                        quadraticTo(
                            size.width * 0.48f,
                            size.height * 0.05f,
                            size.width - strokeW * 0.5f,
                            size.height * 0.80f
                        )
                    }
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF67D6A2),
                                Color(0xFF69CED6),
                                Color(0xFF7FA2F7)
                            )
                        ),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.auth_subtitle),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Normal
            ),
            color = subtitleColor,
            textAlign = TextAlign.Start,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .staggeredEntrance(index = 4, key = "welcome_sub", offsetYDp = 12.dp)
        )

        Spacer(modifier = Modifier.weight(0.45f))
        Spacer(modifier = Modifier.height(34.dp))

        Button(
            onClick = onGetStarted,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = ctaContainer,
                contentColor = ctaContent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .shadow(
                    elevation = if (palette.isDark) 0.dp else 12.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.20f),
                    spotColor = Color.Black.copy(alpha = 0.20f)
                )
                .staggeredEntrance(index = 5, key = "welcome_cta", offsetYDp = 14.dp)
                .testTag("onboarding_get_started_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.onboarding_get_started),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp
                    )
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            TextButton(
                onClick = onAlreadyHaveAccount,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .staggeredEntrance(index = 6, key = "welcome_login", offsetYDp = 10.dp)
                    .testTag("onboarding_have_account_button")
            ) {
                Text(
                    text = stringResource(R.string.onboarding_have_account),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = secondaryLinkColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun NameStep(
    name: String,
    onNameChange: (String) -> Unit,
    onContinue: () -> Unit
) {
    val palette = LocalFichasPalette.current
    val previewName = name.trim().ifEmpty { "Settle" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(28.dp))

        // Clean neutral glass greeting preview card
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .rotate(-1.5f)
                .liquidGlassSurface(RoundedCornerShape(22.dp), elevation = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.hairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = previewName.first().uppercaseChar().toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.onboarding_name_preview, previewName),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.onboarding_summary_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(palette.accentBlue)
                )
            }
        }

        Spacer(modifier = Modifier.height(38.dp))

        Text(
            text = stringResource(R.string.onboarding_name_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.onboarding_name_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Borderless native iOS-style input
        TextField(
            value = name,
            onValueChange = { if (it.length <= 32) onNameChange(it) },
            placeholder = {
                Text(
                    text = stringResource(R.string.onboarding_name_placeholder),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.tertiaryInk
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (name.isNotEmpty()) {
                    IconButton(onClick = { onNameChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onContinue() }),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.hairline, RoundedCornerShape(14.dp))
                .testTag("onboarding_name_input")
        )

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_name_continue_button")
        ) {
            Text(
                text = stringResource(R.string.onboarding_continue),
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ThemeStep(
    themeMode: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    onContinue: () -> Unit
) {
    val palette = LocalFichasPalette.current
    val activeDescRes = when (themeMode) {
        ThemeMode.SYSTEM -> R.string.onboarding_theme_desc_system
        ThemeMode.LIGHT -> R.string.onboarding_theme_desc_light
        ThemeMode.DARK -> R.string.onboarding_theme_desc_dark
    }
    val activeLabelRes = when (themeMode) {
        ThemeMode.SYSTEM -> R.string.onboarding_theme_system
        ThemeMode.LIGHT -> R.string.onboarding_theme_light
        ThemeMode.DARK -> R.string.onboarding_theme_dark
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = stringResource(R.string.onboarding_theme_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.onboarding_theme_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(34.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThemePreviewOptionCard(
                mode = ThemeMode.SYSTEM,
                label = stringResource(R.string.onboarding_theme_system),
                selected = themeMode == ThemeMode.SYSTEM,
                onClick = { onSelectTheme(ThemeMode.SYSTEM) },
                modifier = Modifier.weight(1f)
            )
            ThemePreviewOptionCard(
                mode = ThemeMode.LIGHT,
                label = stringResource(R.string.onboarding_theme_light),
                selected = themeMode == ThemeMode.LIGHT,
                onClick = { onSelectTheme(ThemeMode.LIGHT) },
                modifier = Modifier.weight(1f)
            )
            ThemePreviewOptionCard(
                mode = ThemeMode.DARK,
                label = stringResource(R.string.onboarding_theme_dark),
                selected = themeMode == ThemeMode.DARK,
                onClick = { onSelectTheme(ThemeMode.DARK) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${stringResource(R.string.settings_appearance)}: ${stringResource(activeLabelRes)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(activeDescRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_theme_continue_button")
        ) {
            Text(
                text = stringResource(R.string.onboarding_continue),
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ThemePreviewOptionCard(
    mode: ThemeMode,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else palette.hairline,
        animationSpec = tween(200),
        label = "theme_card_border"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 0.985f,
        animationSpec = SettlePhysics.BouncyPop,
        label = "theme_card_scale"
    )
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .springClickable(pressedScale = 0.93f, onClick = onClick)
            .testTag("onboarding_theme_${mode.name.lowercase()}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.5.dp, palette.hairline, RoundedCornerShape(14.dp))
            ) {
                when (mode) {
                    ThemeMode.LIGHT -> MiniDeckPreview(isDark = false)
                    ThemeMode.DARK -> MiniDeckPreview(isDark = true)
                    ThemeMode.SYSTEM -> {
                        MiniDeckPreview(isDark = false)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(
                                    GenericShape { size, _ ->
                                        moveTo(size.width, 0f)
                                        lineTo(size.width, size.height)
                                        lineTo(0f, size.height)
                                        close()
                                    }
                                )
                        ) {
                            MiniDeckPreview(isDark = true)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AnimatedVisibility(
                    visible = selected,
                    enter = scaleIn(
                        initialScale = 0.25f,
                        animationSpec = spring(
                            dampingRatio = 0.55f,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeIn(tween(120)),
                    exit = scaleOut(targetScale = 0.2f, animationSpec = tween(100)) + fadeOut(tween(80))
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MiniDeckPreview(isDark: Boolean) {
    val bg = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7)
    val card = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val line = if (isDark) Color(0x4DFFFFFF) else Color(0x33000000)
    val dots = listOf(Color(0xFFFF453A), Color(0xFFFF9F0A), Color(0xFF30D158))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.50f)
                .height(6.dp)
                .clip(CircleShape)
                .background(line)
        )
        dots.forEach { dotColor ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(card)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .border(1.4.dp, dotColor, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.70f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(line)
                )
            }
        }
    }
}

@Composable
private fun GoogleSignInStep(
    preferredName: String,
    themeMode: ThemeMode,
    isLoading: Boolean,
    errorMessage: String?,
    onSignInClick: () -> Unit
) {
    val palette = LocalFichasPalette.current
    val cleanName = preferredName.trim()
    val themeLabel = when (themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.onboarding_theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.onboarding_theme_light)
        ThemeMode.DARK -> stringResource(R.string.onboarding_theme_dark)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(0.5f))

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (cleanName.ifEmpty { "S" }).first().uppercaseChar().toString(),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.onboarding_summary_label),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = cleanName.ifEmpty { "Google Cloud" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = palette.accentGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceElevated.copy(alpha = 0.65f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.settings_appearance)}: $themeLabel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Google Cloud",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = if (cleanName.isNotEmpty()) {
                stringResource(R.string.onboarding_auth_title_named, cleanName)
            } else {
                stringResource(R.string.onboarding_auth_title_generic)
            },
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.onboarding_auth_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(20.dp))

        if (errorMessage != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.accentRed.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.accentRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .shadow(
                    elevation = if (palette.isDark) 0.dp else 2.dp,
                    shape = RoundedCornerShape(14.dp),
                    ambientColor = Color.Black.copy(alpha = 0.08f)
                )
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = !isLoading, onClick = onSignInClick)
                .testTag("google_sign_in_button"),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(
                width = 1.dp,
                color = if (palette.isDark) Color.Transparent else Color(0xFFDADCE0)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color(0xFF1C1C1E),
                        strokeWidth = 2.dp
                    )
                } else {
                    GoogleGLogo(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.auth_sign_in_google),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF1C1C1E)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(R.string.onboarding_auth_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

/**
 * Kit-standard capsule Page Control pill in translucent Liquid Glass.
 */
@Composable
private fun CapsulePageControl(
    totalSteps: Int,
    currentStep: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    val pillBg = if (palette.isDark) Color(0xCC1C1C1E) else Color(0xD9FFFFFF)
    val pillBorder = if (palette.isDark) Color(0x26FFFFFF) else Color(0x18000000)

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(pillBg)
            .border(0.8.dp, pillBorder, CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalSteps) { index ->
            val isActive = index == currentStep
            val dotSize by animateDpAsState(
                targetValue = if (isActive) 8.dp else 7.dp,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "page_dot_size_$index"
            )
            val dotColor by animateColorAsState(
                targetValue = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    if (palette.isDark) Color(0x4DFFFFFF) else Color(0x33000000)
                },
                animationSpec = tween(200),
                label = "page_dot_color_$index"
            )
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

/**
 * Three overlapping tilted task cards with subtle floating confetti accents matching the
 * light and dark welcome screen artwork.
 */
@Composable
private fun WelcomeFloatingCardStack(modifier: Modifier = Modifier) {
    val palette = LocalFichasPalette.current
    val isDark = palette.isDark
    val infinite = rememberInfiniteTransition(label = "welcome_cards_float")
    val bob by infinite.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cards_bob"
    )

    val cardBg = if (isDark) Color(0xFF232730) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0x1EFFFFFF) else Color(0x12000000)
    val cardShadow = if (isDark) Color.Black.copy(alpha = 0.50f) else Color.Black.copy(alpha = 0.10f)
    val titlePrimary = if (isDark) Color(0xFFF3F5F8) else Color(0xFF15181E)
    val titleSecondary = if (isDark) Color(0xFFE5E9F0) else Color(0xFF232730)
    val iconMuted = if (isDark) Color(0xFF8B93A1) else Color(0xFF939AA6)
    val dotSepColor = if (isDark) Color(0xFF6B7280) else Color(0xFFB5BBC5)

    val redRing = if (isDark) Color(0xFFF06A63) else Color(0xFFE35B54)
    val redPillBg = if (isDark) Color(0xFF6E3436) else Color(0xFFFFB5B0)
    val redPillInk = if (isDark) Color(0xFFF5A7A1) else Color(0xFF6B201C)

    val amberRing = if (isDark) Color(0xFFF4B64B) else Color(0xFFECA836)
    val amberPillBg = if (isDark) Color(0xFF5E4627) else Color(0xFFF9CE88)
    val amberPillInk = if (isDark) Color(0xFFF5C169) else Color(0xFF593B0E)

    val greenRing = if (isDark) Color(0xFF43C98B) else Color(0xFF33B87A)
    val greenPillBg = if (isDark) Color(0xFF22543F) else Color(0xFF8FE0B4)
    val greenPillInk = if (isDark) Color(0xFF8BE0B2) else Color(0xFF144B2E)

    Box(
        modifier = modifier.height(256.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        // Subtle floating confetti accents around the card stack
        // Top-left blue dash
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 76.dp, y = 4.dp)
                .graphicsLayer {
                    rotationZ = 36f
                    translationY = bob * 0.5f
                }
                .width(12.dp)
                .height(5.dp)
                .clip(CircleShape)
                .background(if (isDark) Color(0xFF4D6FB3) else Color(0xFF9EBEEF))
        )
        // Upper-right coral dash
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-18).dp, y = 24.dp)
                .graphicsLayer {
                    rotationZ = -48f
                    translationY = -bob * 0.6f
                }
                .width(11.dp)
                .height(4.5.dp)
                .clip(CircleShape)
                .background(if (isDark) Color(0xFFB56663) else Color(0xFFF0ABA7))
        )
        // Mid-right soft lavender check badge
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-4).dp, y = 62.dp)
                .graphicsLayer {
                    rotationZ = 14f
                    translationY = bob * 0.8f
                }
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (isDark) Color(0x403E4F80) else Color(0x40BFD0F6)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = if (isDark) Color(0xFF7FA3F2) else Color(0xFF7B9CE2),
                modifier = Modifier.size(16.dp)
            )
        }
        // Lower-left amber dash
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 8.dp, y = (-72).dp)
                .graphicsLayer {
                    rotationZ = 28f
                    translationY = -bob * 0.5f
                }
                .width(12.dp)
                .height(4.5.dp)
                .clip(CircleShape)
                .background(if (isDark) Color(0xFFAA8446) else Color(0xFFF2D29B))
        )
        // Bottom-left tiny subtle checkmark
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = if (isDark) Color(0xFF6B7384) else Color(0xFFA0A8B5),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 24.dp, y = (-40).dp)
                .graphicsLayer { translationY = bob * 0.4f }
                .size(15.dp)
        )

        // Card 3 (Bottom, tilted slightly clockwise)
        val card3Shape = RoundedCornerShape(18.dp)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(1f)
                .offset(x = 18.dp, y = 166.dp)
                .fillMaxWidth(0.86f)
                .graphicsLayer {
                    rotationZ = 3.2f
                    translationY = bob * 0.7f
                }
                .staggeredEntrance(index = 2, key = "welcome_card_3", offsetYDp = 18.dp)
                .shadow(
                    elevation = if (isDark) 16.dp else 12.dp,
                    shape = card3Shape,
                    ambientColor = cardShadow,
                    spotColor = cardShadow
                )
                .clip(card3Shape)
                .background(cardBg)
                .border(0.9.dp, cardBorder, card3Shape)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(21.dp)
                        .clip(CircleShape)
                        .border(2.dp, greenRing, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = greenRing,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.onboarding_preview_task_3),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.2).sp
                    ),
                    color = titleSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = dotSepColor
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(greenPillBg)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_preview_meta_3),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = greenPillInk,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.MenuBook,
                    contentDescription = null,
                    tint = iconMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // Card 2 (Middle, nearly level)
        val card2Shape = RoundedCornerShape(18.dp)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(2f)
                .offset(x = 8.dp, y = 106.dp)
                .fillMaxWidth(0.95f)
                .graphicsLayer {
                    rotationZ = 0.3f
                    translationY = -bob * 0.45f
                }
                .staggeredEntrance(index = 1, key = "welcome_card_2", offsetYDp = 16.dp)
                .shadow(
                    elevation = if (isDark) 18.dp else 14.dp,
                    shape = card2Shape,
                    ambientColor = cardShadow,
                    spotColor = cardShadow
                )
                .clip(card2Shape)
                .background(cardBg)
                .border(0.9.dp, cardBorder, card2Shape)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(21.dp)
                        .clip(CircleShape)
                        .border(2.dp, amberRing, CircleShape)
                )
                Text(
                    text = stringResource(R.string.onboarding_preview_task_2),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.25).sp
                    ),
                    color = titleSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = dotSepColor
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(amberPillBg)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_preview_meta_2),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = amberPillInk,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ShoppingBasket,
                    contentDescription = null,
                    tint = iconMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // Card 1 (Top, tilted counter-clockwise)
        val card1Shape = RoundedCornerShape(20.dp)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(3f)
                .offset(x = (-10).dp, y = 20.dp)
                .fillMaxWidth(0.88f)
                .graphicsLayer {
                    rotationZ = -5.2f
                    translationY = bob * 0.55f
                }
                .staggeredEntrance(index = 0, key = "welcome_card_1", offsetYDp = 14.dp)
                .shadow(
                    elevation = if (isDark) 22.dp else 18.dp,
                    shape = card1Shape,
                    ambientColor = cardShadow,
                    spotColor = cardShadow
                )
                .clip(card1Shape)
                .background(cardBg)
                .border(0.9.dp, cardBorder, card1Shape)
                .padding(horizontal = 16.dp, vertical = 15.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .border(2.2.dp, redRing, CircleShape)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_preview_task_1),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = titlePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(redPillBg)
                                .padding(horizontal = 11.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_preview_meta_1),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = redPillInk,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = iconMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.20f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -35f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - inset * 0.4f, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 92f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 135f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 223f,
            sweepAngle = 102f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
    }
}
