package com.example.saweather

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase
import com.yourteam.saweather.R
import com.yourteam.saweather.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var languageManager: LanguageManager
    private val TAG = "LoginActivity"

    // Activity result launcher for Google Sign-In
    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        Log.d(TAG, "Google Sign-In result received")
        if (result.resultCode == RESULT_OK) {
            val data = result.data
            try {
                val task = GoogleSignIn.getSignedInAccountFromIntent(data)
                val account = task.getResult(ApiException::class.java)
                Log.d(TAG, "Google Sign-In successful: ${account?.email}")

                account?.idToken?.let { idToken ->
                    firebaseAuthWithGoogle(idToken)
                } ?: run {
                    Log.e(TAG, "Google sign in failed: ID token is null")
                    showToast(getString(R.string.authentication_failed))
                    setButtonsEnabled(true)
                }
            } catch (e: ApiException) {
                Log.e(TAG, "Google sign in failed: ${e.statusCode} - ${e.message}", e)
                val errorMessage = when (e.statusCode) {
                    10 -> getString(R.string.update_play_services)
                    7 -> getString(R.string.network_error)
                    12501, 12502 -> getString(R.string.sign_in_cancelled)
                    else -> getString(R.string.sign_in_failed)
                }
                showToast(errorMessage)
                setButtonsEnabled(true)
            }
        } else {
            Log.d(TAG, "Google sign in cancelled by user")
            setButtonsEnabled(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Language Manager FIRST
        languageManager = LanguageManager(this)
        languageManager.applySavedLanguage()

        try {
            binding = ActivityLoginBinding.inflate(layoutInflater)
            setContentView(binding.root)

            // Initialize Firebase Auth
            auth = Firebase.auth

            // Configure Google Sign In
            configureGoogleSignIn()

            Log.d(TAG, "LoginActivity created successfully - Firebase Auth initialized")
            setupClickListeners()
            setupLanguageSpinner()

            // Check if we're coming from logout
            val fromLogout = intent.getBooleanExtra("FROM_LOGOUT", false)
            if (fromLogout) {
                showToast(getString(R.string.logged_out_success))
                clearFields()
            } else {
                // Only auto-login if not coming from logout
                checkCurrentUser()
            }

        } catch (e: Exception) {
            Log.e(TAG, "CRASH in LoginActivity onCreate: ${e.message}", e)
            showToast(getString(R.string.app_crashed))
        }
    }

    private fun setupLanguageSpinner() {
        val languages = arrayOf(
            getString(R.string.language_english),
            getString(R.string.language_afrikaans),
            getString(R.string.language_zulu)
        )

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, languages)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.languageSpinner.adapter = adapter

        // Set current language selection
        val currentLanguage = languageManager.getCurrentLanguage()
        val position = when (currentLanguage) {
            "af" -> 1 // Afrikaans
            "zu" -> 2 // Zulu
            else -> 0 // English
        }
        binding.languageSpinner.setSelection(position)

        // Language change listener
        binding.languageSpinner.setOnItemSelectedListener(object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>, view: android.view.View?, position: Int, id: Long) {
                when (position) {
                    0 -> {
                        if (languageManager.getCurrentLanguage() != "en") {
                            languageManager.setAppLanguage("en")
                            recreate()
                        }
                    }
                    1 -> {
                        if (languageManager.getCurrentLanguage() != "af") {
                            languageManager.setAppLanguage("af")
                            recreate()
                        }
                    }
                    2 -> {
                        if (languageManager.getCurrentLanguage() != "zu") {
                            languageManager.setAppLanguage("zu")
                            recreate()
                        }
                    }
                }
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>) {}
        })
    }

    private fun configureGoogleSignIn() {
        try {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build()

            googleSignInClient = GoogleSignIn.getClient(this, gso)
            Log.d(TAG, "Google Sign-In configured successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error configuring Google Sign-In: ${e.message}", e)
            showToast(getString(R.string.google_signin_error))
        }
    }

    private fun checkCurrentUser() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            Log.d(TAG, "User already logged in: ${currentUser.email}")
            showToast(getString(R.string.welcome_back_message, currentUser.email))
            safeNavigateToMainApp("AUTO_LOGIN")
        } else {
            Log.d(TAG, "No user currently logged in")
        }
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            // Safe null handling with ?. operator
            val email = binding.etEmail.text?.toString()?.trim() ?: ""
            val password = binding.etPassword.text?.toString()?.trim() ?: ""

            if (email.isNotEmpty() && password.isNotEmpty()) {
                if (isValidEmail(email)) {
                    loginUserWithFirebase(email, password)
                } else {
                    showToast(getString(R.string.invalid_email))
                }
            } else {
                showToast(getString(R.string.fill_all_fields))
            }
        }

        binding.btnRegister.setOnClickListener {
            // Redirect to registration page instead of auto-registering
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }

        // Google Sign-In button click listener
        binding.btnGoogleSignIn.setOnClickListener {
            signInWithGoogle()
        }

        // Forgot password click listener
        binding.tvForgotPassword.setOnClickListener {
            showToast(getString(R.string.forgot_password_coming_soon))
        }
    }

    private fun signInWithGoogle() {
        Log.d(TAG, "Starting Google Sign-In flow")
        setButtonsEnabled(false)

        try {
            val signInIntent = googleSignInClient.signInIntent
            googleSignInLauncher.launch(signInIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting Google Sign-In: ${e.message}", e)
            showToast(getString(R.string.google_signin_start_error))
            setButtonsEnabled(true)
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        Log.d(TAG, "Authenticating with Firebase using Google token")

        val credential = GoogleAuthProvider.getCredential(idToken, null)

        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Firebase authentication with Google successful")
                    val user = auth.currentUser
                    user?.let {
                        Log.d(TAG, "User signed in: ${it.displayName} (${it.email})")
                        saveGoogleUserToDatabase(it)
                    }
                } else {
                    Log.e(TAG, "Firebase authentication failed", task.exception)
                    showToast(getString(R.string.authentication_failed))
                    setButtonsEnabled(true)
                }
            }
    }

    private fun saveGoogleUserToDatabase(user: com.google.firebase.auth.FirebaseUser) {
        Log.d(TAG, "Saving Google user to database: ${user.uid}")

        val database = Firebase.database
        val userRef = database.getReference("users").child(user.uid)

        // Check if user already exists
        userRef.get().addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) {
                // New Google user - save to database
                val names = user.displayName?.split(" ") ?: listOf("", "")
                val firstName = names.firstOrNull() ?: ""
                val lastName = if (names.size > 1) names.subList(1, names.size).joinToString(" ") else ""

                val userData = hashMapOf(
                    "firstName" to firstName,
                    "lastName" to lastName,
                    "email" to (user.email ?: ""),
                    "phone" to (user.phoneNumber ?: ""),
                    "photoUrl" to (user.photoUrl?.toString() ?: ""),
                    "isGoogleUser" to true,
                    "createdAt" to System.currentTimeMillis()
                )

                userRef.setValue(userData)
                    .addOnSuccessListener {
                        Log.d(TAG, "Google user data saved to database")
                        safeNavigateToMainApp()
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Failed to save Google user data: ${e.message}")
                        // Still navigate to main app even if database save fails
                        safeNavigateToMainApp()
                    }
            } else {
                Log.d(TAG, "Google user already exists in database")
                safeNavigateToMainApp()
            }
        }.addOnFailureListener { e ->
            Log.e(TAG, "Failed to check user existence: ${e.message}")
            // Navigate to main app even if database check fails
            safeNavigateToMainApp()
        }
    }

    private fun clearFields() {
        // Safe clearing with ?. operator
        binding.etEmail.text?.clear()
        binding.etPassword.text?.clear()
    }

    private fun isValidEmail(email: String): Boolean {
        return Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    private fun loginUserWithFirebase(email: String, password: String) {
        Log.d(TAG, "Attempting FIREBASE LOGIN for: $email")

        // Disable buttons during network call
        setButtonsEnabled(false)

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    // Sign in success
                    Log.d(TAG, "Firebase login successful")
                    val user = auth.currentUser
                    showToast(getString(R.string.welcome_back_message, user?.email ?: ""))
                    safeNavigateToMainApp("FIREBASE_LOGIN")
                } else {
                    // Sign in failed
                    Log.e(TAG, "Firebase login failed: ${task.exception?.message}")
                    val errorMessage = when {
                        task.exception?.message?.contains("network", ignoreCase = true) == true ->
                            getString(R.string.network_error)
                        task.exception?.message?.contains("invalid", ignoreCase = true) == true ->
                            getString(R.string.invalid_email_password)
                        task.exception?.message?.contains("user", ignoreCase = true) == true ->
                            getString(R.string.no_account_found)
                        else -> getString(R.string.login_failed_generic)
                    }
                    showToast(errorMessage)
                }
                setButtonsEnabled(true)
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Firebase login failure: ${exception.message}")
                showToast(getString(R.string.login_failed_generic))
                setButtonsEnabled(true)
            }
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        binding.btnLogin.isEnabled = enabled
        binding.btnRegister.isEnabled = enabled
        binding.btnGoogleSignIn.isEnabled = enabled

        binding.btnLogin.text = if (enabled) getString(R.string.sign_in_button) else getString(R.string.signing_in)
        binding.btnRegister.text = if (enabled) getString(R.string.create_account_button) else getString(R.string.please_wait)
    }

    private fun safeNavigateToMainApp(source: String = "GOOGLE_LOGIN") {
        Log.d(TAG, "Navigating to main app from: $source")

        try {
            val intent = Intent(this, WeatherDetailActivity::class.java)
            startActivity(intent)
            finish()
            Log.d(TAG, "✅ NAVIGATION SUCCESSFUL from: $source")
        } catch (e: Exception) {
            Log.e(TAG, "❌ NAVIGATION FAILED from $source: ${e.message}", e)
            showToast(getString(R.string.navigation_failed))
            setButtonsEnabled(true)
        }
    }

    private fun showToast(message: String) {
        try {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Log.e(TAG, "Toast failed: ${e.message}")
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "LoginActivity onStart - Current user: ${auth.currentUser?.email ?: "None"}")
    }
}