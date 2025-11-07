package com.example.saweather

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.util.Log
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase
import com.yourteam.saweather.R
import com.yourteam.saweather.databinding.ActivityRegisterBinding

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private val TAG = "RegisterActivity"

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
                    showToast("Authentication failed: Unable to get ID token")
                    setButtonsEnabled(true)
                }
            } catch (e: ApiException) {
                Log.e(TAG, "Google sign in failed: ${e.statusCode} - ${e.message}", e)
                val errorMessage = when (e.statusCode) {
                    10 -> "Please update Google Play Services"
                    7 -> "Network error. Please check your internet connection"
                    12501 -> "Sign in cancelled" // User cancelled the sign-in
                    12502 -> "Sign in cancelled" // User cancelled the sign-in
                    else -> "Sign in failed. Please try again"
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
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize Firebase Auth
        auth = Firebase.auth

        // Configure Google Sign In
        configureGoogleSignIn()

        setupClickListeners()
        setupClickableSignInText()

        Log.d(TAG, "RegisterActivity initialized")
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
            showToast("Error setting up Google Sign-In")
        }
    }

    private fun setupClickListeners() {
        binding.btnRegister.setOnClickListener {
            registerWithEmail()
        }

        binding.btnGoogleSignIn.setOnClickListener {
            signInWithGoogle()
        }
    }

    private fun setupClickableSignInText() {
        val fullText = "Already have an account? Sign In"
        val spannableString = SpannableString(fullText)

        val clickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
                startActivity(Intent(this@RegisterActivity, LoginActivity::class.java))
                finish()
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.color = Color.parseColor("#2196F3")
                ds.isUnderlineText = false
            }
        }

        val signInText = "Sign In"
        val startIndex = fullText.indexOf(signInText)
        val endIndex = startIndex + signInText.length

        spannableString.setSpan(clickableSpan, startIndex, endIndex, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        binding.tvLoginRedirect.text = spannableString
        binding.tvLoginRedirect.movementMethod = LinkMovementMethod.getInstance()
        binding.tvLoginRedirect.highlightColor = Color.TRANSPARENT
    }

    private fun registerWithEmail() {
        val firstName = binding.etFirstName.text?.toString()?.trim() ?: ""
        val lastName = binding.etLastName.text?.toString()?.trim() ?: ""
        val phone = binding.etPhone.text?.toString()?.trim() ?: ""
        val email = binding.etEmail.text?.toString()?.trim() ?: ""
        val password = binding.etPassword.text?.toString()?.trim() ?: ""

        if (validateInputs(firstName, lastName, phone, email, password)) {
            setButtonsEnabled(false)

            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        Log.d(TAG, "Email registration successful")
                        val user = auth.currentUser
                        user?.let {
                            saveUserToDatabase(it.uid, firstName, lastName, phone, email)
                            showToast("Account created successfully!")
                            safeNavigateToMainApp()
                        }
                    } else {
                        Log.e(TAG, "Email registration failed: ${task.exception?.message}")
                        val errorMessage = when {
                            task.exception?.message?.contains("network", ignoreCase = true) == true ->
                                "Network error. Check your internet connection"
                            task.exception?.message?.contains("email already", ignoreCase = true) == true ->
                                "An account with this email already exists"
                            task.exception?.message?.contains("weak", ignoreCase = true) == true ->
                                "Password is too weak"
                            else -> "Registration failed: ${task.exception?.message}"
                        }
                        showToast(errorMessage)
                    }
                    setButtonsEnabled(true)
                }
                .addOnFailureListener { exception ->
                    Log.e(TAG, "Email registration failure: ${exception.message}")
                    showToast("Registration failed: ${exception.message}")
                    setButtonsEnabled(true)
                }
        }
    }

    private fun validateInputs(
        firstName: String,
        lastName: String,
        phone: String,
        email: String,
        password: String
    ): Boolean {
        // Clear previous errors
        binding.etFirstName.error = null
        binding.etLastName.error = null
        binding.etPhone.error = null
        binding.etEmail.error = null
        binding.etPassword.error = null

        var isValid = true

        if (firstName.isEmpty()) {
            binding.etFirstName.error = "First name is required"
            isValid = false
        }
        if (lastName.isEmpty()) {
            binding.etLastName.error = "Last name is required"
            isValid = false
        }
        if (phone.isEmpty()) {
            binding.etPhone.error = "Phone number is required"
            isValid = false
        }
        if (email.isEmpty()) {
            binding.etEmail.error = "Email is required"
            isValid = false
        } else if (!isValidEmail(email)) {
            binding.etEmail.error = "Valid email is required"
            isValid = false
        }
        if (password.isEmpty()) {
            binding.etPassword.error = "Password is required"
            isValid = false
        } else if (password.length < 6) {
            binding.etPassword.error = "Password must be at least 6 characters"
            isValid = false
        }
        return isValid
    }

    private fun isValidEmail(email: String): Boolean {
        return Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    private fun saveUserToDatabase(
        uid: String,
        firstName: String,
        lastName: String,
        phone: String,
        email: String
    ) {
        val database = Firebase.database
        val usersRef = database.getReference("users")

        val userData = hashMapOf(
            "firstName" to firstName,
            "lastName" to lastName,
            "phone" to phone,
            "email" to email,
            "isGoogleUser" to false,
            "createdAt" to System.currentTimeMillis()
        )

        usersRef.child(uid).setValue(userData)
            .addOnSuccessListener {
                Log.d(TAG, "User data saved to database")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to save user data: ${e.message}")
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
            showToast("Error starting Google Sign-In: ${e.message}")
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
                    showToast("Authentication failed: ${task.exception?.message}")
                    setButtonsEnabled(true)
                }
            }
    }

    private fun saveGoogleUserToDatabase(user: FirebaseUser) {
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

    private fun setButtonsEnabled(enabled: Boolean) {
        binding.btnRegister.isEnabled = enabled
        binding.btnGoogleSignIn.isEnabled = enabled

        binding.btnRegister.text = if (enabled) "Create Account" else "Creating Account..."
    }

    private fun safeNavigateToMainApp() {
        Log.d(TAG, "Navigating to main app")

        try {
            val intent = Intent(this, WeatherDetailActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
        } catch (e: Exception) {
            Log.e(TAG, "Navigation failed: ${e.message}", e)
            showToast("Error navigating to app")
            setButtonsEnabled(true)
        }
    }

    private fun showToast(message: String) {
        runOnUiThread {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "RegisterActivity onStart")

        // Check if user is already signed in
        val currentUser = auth.currentUser
        if (currentUser != null) {
            Log.d(TAG, "User already signed in, redirecting to main app")
            safeNavigateToMainApp()
        }
    }
}