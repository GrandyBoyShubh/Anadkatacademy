package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.AcademyFormat
import com.example.data.AcademyRepository
import com.example.data.FeatureRepository
import com.example.data.RoleStatus
import com.example.data.UiState
import com.example.data.UserRole
import com.example.notifications.FcmTokenManager
import androidx.compose.ui.graphics.Color
import com.example.ui.components.AcademyGradientBackground
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.LiquidGlassSplashScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PendingApprovalScreen
import com.example.ui.screens.StudentPortal
import com.example.ui.screens.TeacherPortal
import com.example.ui.theme.AnadkatAcademyTheme
import com.example.util.ExamNotificationHelper
import com.example.util.RazorpayCheckoutBus
import com.example.util.configureAppCheck
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import com.example.viewmodel.AcademyFeaturesViewModel
import com.example.viewmodel.AiDoubtSolverViewModel
import com.example.viewmodel.PracticeLoopViewModel
import com.example.viewmodel.ProfileViewModel
import com.example.viewmodel.StudentViewModel
import com.example.viewmodel.TeacherViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    private val pendingNavTab = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        ExamNotificationHelper.ensureChannel(this)
        handleNotificationIntent(intent)
        val prefs = getSharedPreferences("academy_theme_prefs", Context.MODE_PRIVATE)
        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkModeOverride by remember {
                mutableStateOf(
                    if (prefs.contains("dark_mode")) prefs.getBoolean("dark_mode", systemDark) else null
                )
            }
            val effectiveDark = darkModeOverride ?: systemDark
            LaunchedEffect(effectiveDark) {
                if (effectiveDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    )
                }
            }
            val targetTab by pendingNavTab
            AnadkatAcademyTheme(
                darkTheme = effectiveDark,
                onSetDark = { dark ->
                    darkModeOverride = dark
                    prefs.edit().putBoolean("dark_mode", dark).apply()
                }
            ) {
                AcademyGradientBackground(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onBackground
                    ) {
                        AcademyAppRoot(
                            initialTabKey = targetTab,
                            onConsumeInitialTab = { pendingNavTab.value = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val tab = intent?.getStringExtra(ExamNotificationHelper.EXTRA_TARGET_TAB)
        if (!tab.isNullOrBlank()) {
            pendingNavTab.value = tab
            intent.removeExtra(ExamNotificationHelper.EXTRA_TARGET_TAB)
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        RazorpayCheckoutBus.dispatchSuccess(razorpayPaymentId, paymentData)
    }

    override fun onPaymentError(code: Int, description: String?, paymentData: PaymentData?) {
        RazorpayCheckoutBus.dispatchError(code, description)
    }
}

@Composable
private fun AcademyAppRoot(
    initialTabKey: String?,
    onConsumeInitialTab: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            val isGoogleSignedIn = user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
            val isPasswordSignedIn = user.providerData.any { it.providerId == com.google.firebase.auth.EmailAuthProvider.PROVIDER_ID }
            AuthenticatedAcademyShell(
                uid = user.uid,
                email = user.email.orEmpty(),
                emailVerified = user.isEmailVerified,
                isGoogleSignedIn = isGoogleSignedIn,
                isPasswordSignedIn = isPasswordSignedIn,
                defaultDisplayName = if (user.email.orEmpty().endsWith("@${AcademyFormat.USERNAME_EMAIL_DOMAIN}", ignoreCase = true)) {
                    ""
                } else {
                    user.displayName.orEmpty()
                },
                initialTabKey = initialTabKey,
                onConsumeInitialTab = onConsumeInitialTab
            )
        }
    }
}

@Composable
private fun AuthenticatedAcademyShell(
    uid: String,
    email: String,
    emailVerified: Boolean,
    isGoogleSignedIn: Boolean,
    isPasswordSignedIn: Boolean,
    defaultDisplayName: String,
    initialTabKey: String?,
    onConsumeInitialTab: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val repository = remember(context) { AcademyRepository(context.applicationContext) }
    val featureRepository = remember(context) { FeatureRepository(context.applicationContext) }
    val isPrimaryAdmin = AcademyFormat.isPrimaryAdminEmail(email) && emailVerified && isGoogleSignedIn
    val isCoAdminEligible = (emailVerified && isGoogleSignedIn) ||
        (isPasswordSignedIn && AcademyFormat.isAcademyUsernameEmail(email))

    val profileViewModel: ProfileViewModel = viewModel(
        key = "profile_${uid}_${isGoogleSignedIn}_$isPasswordSignedIn",
        factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    uid = uid,
                    repository = repository,
                    email = if (!isPrimaryAdmin) email else "",
                    isCoAdminEligible = !isPrimaryAdmin && isCoAdminEligible
                )
            }
        }
    )

    val profileState by profileViewModel.profileState.collectAsStateWithLifecycle()
    val batchesState by profileViewModel.batchesState.collectAsStateWithLifecycle()
    val isCoAdminState by profileViewModel.isCoAdminState.collectAsStateWithLifecycle()
    val profileBusy by profileViewModel.busy.collectAsStateWithLifecycle()
    val profileFeedback by profileViewModel.feedback.collectAsStateWithLifecycle()

    val isMainAdmin = isPrimaryAdmin || (isCoAdminEligible && isCoAdminState == true)

    val loadedProfile = (profileState as? UiState.Success)?.data
    LaunchedEffect(
        loadedProfile?.uid,
        loadedProfile?.profileComplete,
        loadedProfile?.role,
        loadedProfile?.branch,
        loadedProfile?.board,
        loadedProfile?.grade,
        loadedProfile?.stream,
        loadedProfile?.alertsEnabled
    ) {
        if (loadedProfile != null && loadedProfile.profileComplete) {
            FcmTokenManager.syncProfileAndTopics(context.applicationContext, loadedProfile)
        }
    }

    val performSignOut: () -> Unit = {
        FcmTokenManager.clearSubscriptionsOnSignOut(context.applicationContext)
        signOut(credentialManager = credentialManager, scope = scope)
    }

    val isSessionLoading = (!isPrimaryAdmin && isCoAdminState == null) || profileState is UiState.Loading

    Box(modifier = Modifier.fillMaxSize()) {
        if (!isSessionLoading) {
            when (val state = profileState) {
                is UiState.Loading -> Unit
                is UiState.Error -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ErrorNoticeCard(message = state.message)
                Spacer(Modifier.height(16.dp))
                Button(onClick = performSignOut) {
                    Text("Sign Out")
                }
            }
        }
        is UiState.Success -> {
            val profile = state.data
            if (profile == null || !profile.profileComplete) {
                OnboardingScreen(
                    defaultDisplayName = defaultDisplayName,
                    isMainAdmin = isMainAdmin,
                    batches = (batchesState as? UiState.Success)?.data.orEmpty(),
                    busy = profileBusy,
                    errorMessage = profileFeedback,
                    onSaveTeacher = { name, phone, subjects, branches ->
                        profileViewModel.saveTeacher(
                            name, phone, subjects, branches,
                            isUpdate = profile != null,
                            isApprovedAdmin = isMainAdmin
                        )
                    },
                    onSaveStudent = { name, sPhone, pPhone, pName, addr, board, grade, stream, branch, roll, batchId ->
                        profileViewModel.saveStudent(
                            name, sPhone, pPhone, pName, addr, board, grade, stream, branch, roll, batchId,
                            isUpdate = profile != null
                        )
                    },
                    onSaveParent = { name, phone, branch, childHint ->
                        profileViewModel.saveParent(
                            fullName = name,
                            phone = phone,
                            branch = branch,
                            childHint = childHint,
                            isUpdate = profile != null
                        )
                    },
                    onSignOut = performSignOut
                )
            } else if (profile.roleEnum == UserRole.PARENT && !isMainAdmin) {
                val parentViewModel: com.example.viewmodel.ParentViewModel = viewModel(
                    key = "parent_$uid",
                    factory = viewModelFactory {
                        initializer {
                            com.example.viewmodel.ParentViewModel(
                                parentUid = uid,
                                repository = repository,
                                featureRepository = featureRepository
                            )
                        }
                    }
                )
                com.example.ui.screens.ParentPortal(
                    profile = profile,
                    viewModel = parentViewModel,
                    onToggleAlerts = { enabled -> profileViewModel.toggleAlerts(enabled) },
                    onSignOut = performSignOut
                )
            } else if (profile.roleEnum == UserRole.TEACHER || isMainAdmin) {
                if (!isMainAdmin && profile.roleStatusEnum != RoleStatus.APPROVED) {
                    PendingApprovalScreen(
                        profile = profile,
                        onSignOut = performSignOut
                    )
                } else {
                    val teacherViewModel: TeacherViewModel = viewModel(
                        key = "teacher_${uid}_${isMainAdmin}_$isPrimaryAdmin",
                        factory = viewModelFactory {
                            initializer {
                                TeacherViewModel(
                                    repository = repository,
                                    isMainAdmin = isMainAdmin,
                                    isPrimaryAdmin = isPrimaryAdmin,
                                    currentUid = uid
                                )
                            }
                        }
                    )
                    val featuresViewModel: AcademyFeaturesViewModel = viewModel(
                        key = "features_teacher_${uid}_$isMainAdmin",
                        factory = viewModelFactory {
                            initializer {
                                AcademyFeaturesViewModel(
                                    featureRepo = featureRepository,
                                    uid = uid,
                                    isTeacher = true,
                                    isMainAdmin = isMainAdmin
                                )
                            }
                        }
                    )
                    val practiceViewModel: PracticeLoopViewModel = viewModel(
                        key = "practice_teacher_$uid",
                        factory = viewModelFactory {
                            initializer { PracticeLoopViewModel(featureRepository) }
                        }
                    )
                    TeacherPortal(
                        profile = profile,
                        isMainAdmin = isMainAdmin,
                        isPrimaryAdmin = isPrimaryAdmin,
                        viewModel = teacherViewModel,
                        featuresViewModel = featuresViewModel,
                        practiceViewModel = practiceViewModel,
                        initialTabKey = initialTabKey,
                        onConsumeInitialTab = onConsumeInitialTab,
                        onToggleAlerts = { enabled -> profileViewModel.toggleAlerts(enabled) },
                        onSignOut = performSignOut
                    )
                }
            } else {
                val studentViewModel: StudentViewModel = viewModel(
                    key = "student_$uid",
                    factory = viewModelFactory {
                        initializer { StudentViewModel(uid, repository) }
                    }
                )
                val aiDoubtViewModel: AiDoubtSolverViewModel = viewModel(
                    key = "ai_doubt_$uid",
                    factory = viewModelFactory {
                        initializer { AiDoubtSolverViewModel(uid, repository) }
                    }
                )
                val featuresViewModel: AcademyFeaturesViewModel = viewModel(
                    key = "features_student_$uid",
                    factory = viewModelFactory {
                        initializer {
                            AcademyFeaturesViewModel(
                                featureRepo = featureRepository,
                                uid = uid,
                                isTeacher = false,
                                isMainAdmin = false
                            )
                        }
                    }
                )
                val practiceViewModel: PracticeLoopViewModel = viewModel(
                    key = "practice_student_$uid",
                    factory = viewModelFactory {
                        initializer { PracticeLoopViewModel(featureRepository) }
                    }
                )
                StudentPortal(
                    profile = profile,
                    profileViewModel = profileViewModel,
                    viewModel = studentViewModel,
                    aiDoubtViewModel = aiDoubtViewModel,
                    featuresViewModel = featuresViewModel,
                    practiceViewModel = practiceViewModel,
                    initialTabKey = initialTabKey,
                    onConsumeInitialTab = onConsumeInitialTab,
                    onSignOut = performSignOut
                )
            }
        }
        }
        }

        AnimatedVisibility(
            visible = isSessionLoading,
            exit = fadeOut(
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            ) + scaleOut(
                targetScale = 1.03f,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            )
        ) {
            LiquidGlassSplashScreen(label = "Loading your portal")
        }
    }
}
