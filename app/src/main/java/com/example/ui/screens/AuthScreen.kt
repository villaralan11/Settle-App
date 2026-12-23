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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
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
import com.example.ui.components.glassSheenOnEnter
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

    val animatedBackground by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.background,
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

    val palette = LocalFichasPalette.current
    val subtleGlow = if (palette.isDark) Color(0x14FFFFFF) else Color(0x33FFFFFF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedBackground)
            .drawBehind {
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
            // Top bar: centered Settle wordmark + capsule Liquid Glass Page Control
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp)
            ) {
                if (currentStep > 0) {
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(0.75f))

        GlassWelcomeTaskRows(modifier = Modifier.padding(vertical = 8.dp))

        Spacer(modifier = Modifier.weight(0.75f))

        Text(
            text = stringResource(R.string.auth_title),
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 33.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.staggeredEntrance(index = 3, key = "welcome_title", offsetYDp = 14.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.auth_subtitle),
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 14.dp)
                .staggeredEntrance(index = 4, key = "welcome_sub", offsetYDp = 12.dp)
        )

        Spacer(modifier = Modifier.weight(0.62f))

        Button(
            onClick = onGetStarted,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .shadow(
                    elevation = if (palette.isDark) 18.dp else 10.dp,
                    shape = CircleShape,
                    ambientColor = if (palette.isDark) Color(0x38FFFFFF) else Color(0x22000000),
                    spotColor = if (palette.isDark) Color(0x38FFFFFF) else Color(0x22000000)
                )
                .staggeredEntrance(index = 5, key = "welcome_cta", offsetYDp = 14.dp)
                .testTag("onboarding_get_started_button")
        ) {
            Text(
                text = stringResource(R.string.onboarding_get_started),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onAlreadyHaveAccount,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .staggeredEntrance(index = 6, key = "welcome_login", offsetYDp = 10.dp)
                .testTag("onboarding_have_account_button")
        ) {
            Text(
                text = stringResource(R.string.onboarding_have_account),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = palette.accentActionBlue
            )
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
 * Three real cascading Liquid Glass task rows with subtle priority-tinted top edge glow.
 */
@Composable
private fun GlassWelcomeTaskRows(modifier: Modifier = Modifier) {
    val palette = LocalFichasPalette.current
    val infinite = rememberInfiniteTransition(label = "glass_rows_float")
    val bob by infinite.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rows_bob"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidGlassWelcomeTaskRow(
            accentColor = palette.accentRed,
            title = stringResource(R.string.onboarding_preview_task_1),
            meta = stringResource(R.string.onboarding_preview_meta_1),
            sheenDelayMs = 200L,
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .graphicsLayer { translationY = bob * 0.7f }
                .staggeredEntrance(index = 0, key = "welcome_row_0", offsetYDp = 16.dp)
        )
        LiquidGlassWelcomeTaskRow(
            accentColor = palette.accentAmber,
            title = stringResource(R.string.onboarding_preview_task_2),
            meta = stringResource(R.string.onboarding_preview_meta_2),
            sheenDelayMs = 380L,
            modifier = Modifier
                .fillMaxWidth(0.91f)
                .graphicsLayer { translationY = -bob * 0.45f }
                .staggeredEntrance(index = 1, key = "welcome_row_1", offsetYDp = 16.dp)
        )
        LiquidGlassWelcomeTaskRow(
            accentColor = palette.accentGreen,
            title = stringResource(R.string.onboarding_preview_task_3),
            meta = stringResource(R.string.onboarding_preview_meta_3),
            sheenDelayMs = 560L,
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .graphicsLayer { translationY = bob * 0.9f }
                .staggeredEntrance(index = 2, key = "welcome_row_2", offsetYDp = 16.dp)
        )
    }
}

@Composable
private fun LiquidGlassWelcomeTaskRow(
    accentColor: Color,
    title: String,
    meta: String,
    sheenDelayMs: Long,
    modifier: Modifier = Modifier
) {
    val palette = LocalFichasPalette.current
    val shape = RoundedCornerShape(18.dp)
    val glassFill = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xEB222429),
                Color(0xD915171B)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xF5FFFFFF),
                Color(0xE6F4F6FA)
            )
        )
    }
    val rimBrush = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x38FFFFFF),
                Color(0x14FFFFFF),
                Color(0x1FFFFFFF)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0x16000000),
                Color(0x20000000)
            )
        )
    }
    val topGlowAlpha = if (palette.isDark) 0.24f else 0.16f
    val topLineAlpha = if (palette.isDark) 0.85f else 0.65f

    Box(
        modifier = modifier
            .drawBehind {
                // Soft elliptical ambient priority bloom hugging the top edge with zero hard arc clip
                val glowRadius = size.width * 0.44f
                scale(scaleX = 1f, scaleY = 0.17f, pivot = Offset(size.width * 0.5f, 0f)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = topGlowAlpha * 1.15f),
                                accentColor.copy(alpha = topGlowAlpha * 0.42f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = glowRadius
                        ),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = glowRadius
                    )
                }
            }
            .shadow(
                elevation = if (palette.isDark) 12.dp else 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.10f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.10f)
            )
            .clip(shape)
            .background(glassFill)
            .border(0.9.dp, rimBrush, shape)
            .glassSheenOnEnter(key = title, delayMs = sheenDelayMs)
            .drawBehind {
                // Inner top glass reflection bloom
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = topGlowAlpha * 0.7f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.width * 0.46f
                    ),
                    size = Size(size.width, size.height * 0.55f)
                )
                // Crisp specular hairline shimmer along the top edge
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accentColor.copy(alpha = topLineAlpha),
                            Color.White.copy(alpha = if (palette.isDark) 0.85f else 0.95f),
                            accentColor.copy(alpha = topLineAlpha),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.12f, 0.7.dp.toPx()),
                    end = Offset(size.width * 0.88f, 0.7.dp.toPx()),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            .padding(horizontal = 16.dp, vertical = 15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .border(2.dp, accentColor, CircleShape)
            )
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = "  ·  $meta",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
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
