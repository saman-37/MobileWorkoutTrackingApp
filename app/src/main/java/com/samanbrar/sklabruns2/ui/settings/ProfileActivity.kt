package com.samanbrar.sklabruns2.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.samanbrar.sklabruns2.R
import java.io.File

class ProfileActivity : AppCompatActivity() {

    // one SharedPreferences used for both save & load (have helper functions below)
    private val prefs by lazy { getSharedPreferences("profile", MODE_PRIVATE) }

    // uri given to the camera to write the full-size image
    private var cameraUri: Uri? = null

    // keep a reference to the avatar ImageView for use in callbacks
    private lateinit var imgAvatar: ImageView

    //using our good practise to ask user's consent when they download app, as professor asked in the sample runs
    // For camera permission
    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                openCamera()
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    // For picking photo from gallery
    private val pickGallery =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { imgAvatar.setImageURI(it) }
        }

    // Camera launcher (writes to cameraUri via FileProvider)
    private val takePicture = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok && cameraUri != null) {
            findViewById<ImageView>(R.id.imgAvatar).setImageURI(cameraUri)
            prefs.edit().putString("photoUri", cameraUri.toString()).apply()
        } else {
            Toast.makeText(this, "photo is not captured", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        imgAvatar = findViewById(R.id.imgAvatar)

        // applies system bar insets to the content container, here is LinearLayout with id "main"
        val root = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        // loads previously saved data (first run falls back to defaults)
        loadProfile()
    }

    //=========================================================================================//
    // ================================Click Listeners ========================================//
    /*
    save button captures the current information in the EditText(s) and Radio Button
     */
    fun onSaveClicked(view: View) {
        saveProfile()
        //to make it more user friendly (letting the user know that the data is saved)
        Toast.makeText(this, "Profile saved!", Toast.LENGTH_SHORT).show()
        finish()
    }

    /*
   cancel button does nothing; exits the activity
    */
    fun onCancelClicked(view: View) {
        finish()
    }

    //helper function to skip asking permission multiple times
    private fun hasCameraPermission(): Boolean =
        checkSelfPermission(Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED

    /*
    take photo(camera) button gives 2 options of either choose from gallery or take photo, now implementing only camera as needed
     */
    fun onChangePhotoClicked(view: View) {
        AlertDialog.Builder(this)
            .setTitle("Pick Profile Picture")
            .setItems(arrayOf("Open Camera", "Select from Gallery")) { _, which ->
                when (which) {
                    0 -> {
                        // if you already requested CAMERA at first launch, just open
                        if (hasCameraPermission()) openCamera()
                        else requestCameraPermission.launch(Manifest.permission.CAMERA)
                    }
                    1 -> pickGallery.launch("image/*") // system gallery/doc picker
                }
            }
            .show()
    }

    //=========================================================================================//
    //================= Two private (suggested by professor) helper function methods =========//

    /*
    loads user data that has already been saved
     */
    private fun loadProfile() {
        findViewById<EditText>(R.id.etName).setText(prefs.getString("name", "") ?: "")
        findViewById<EditText>(R.id.etEmail).setText(prefs.getString("email", "") ?: "")
        findViewById<EditText>(R.id.etPhone).setText(prefs.getString("phone", "") ?: "")
        findViewById<EditText>(R.id.etClassYear).setText(prefs.getString("classYear", "") ?: "")
        findViewById<EditText>(R.id.etMajor).setText(prefs.getString("major", "") ?: "")

        val group = findViewById<RadioGroup>(R.id.rgGender)
        when (prefs.getString("gender", "") ?: "") {
            "Male" -> group.check(R.id.rbMale)
            "Female" -> group.check(R.id.rbFemale)
            else -> group.clearCheck() // first run: nothing selected
        }

        // Restore avatar preview if we have one
        prefs.getString("photoUri", null)?.let { s ->
            if (s.isNotBlank()) {
                findViewById<ImageView>(R.id.imgAvatar).setImageURI(Uri.parse(s))
            }
        }
    }

    /*
    saves the user data saveProfile()
     */
    private fun saveProfile() {
        val name = findViewById<EditText>(R.id.etName).text.toString().trim()
        val email = findViewById<EditText>(R.id.etEmail).text.toString().trim()
        val phone = findViewById<EditText>(R.id.etPhone).text.toString().trim()
        val classYear = findViewById<EditText>(R.id.etClassYear).text.toString().trim()
        val major = findViewById<EditText>(R.id.etMajor).text.toString().trim()

        val group = findViewById<RadioGroup>(R.id.rgGender)
        val genderId = group.checkedRadioButtonId
        val gender = if (genderId != -1)
            findViewById<RadioButton>(genderId).text.toString()
        else ""

        prefs.edit()
            .putString("name", name)
            .putString("email", email)
            .putString("phone", phone)
            .putString("classYear", classYear)
            .putString("major", major)
            .putString("gender", gender)
            .apply()
    }

    /*
     Create a FileProvider Uri & start camera app to capture full-size image.
     */
    private fun openCamera() { // renamed from launchCamera() to match calls above
        // Ensure a cache/images/ directory exists
        val imgDir = File(cacheDir, "images").apply { mkdirs() }
        val imgFile = File.createTempFile("avatar_", ".jpg", imgDir)

        cameraUri = FileProvider.getUriForFile(
            this, "${packageName}.fileprovider", imgFile
        )
        cameraUri?.let { takePicture.launch(it) }
    }
}