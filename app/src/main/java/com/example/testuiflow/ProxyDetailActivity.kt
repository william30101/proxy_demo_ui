package com.example.testuiflow

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.testuiflow.model.AuthType
import com.example.testuiflow.model.TestState

import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class ProxyDetailActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_ID = "extra_profile_id"
        fun intent(ctx: Context, id: String?): Intent = Intent(ctx, ProxyDetailActivity::class.java).apply {
            putExtra(EXTRA_ID, id)
        }
    }

    private val vm: ProxyDetailViewModel by viewModels {
        val id = intent.getStringExtra(EXTRA_ID)
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repo = ServiceLocator.repo
                val initial = runBlocking { id?.let { repo.getById(it) } }
                @Suppress("UNCHECKED_CAST")
                return ProxyDetailViewModel(repo, initial) as T
            }
        }
    }

    // Views
    private lateinit var switchEnable: MaterialSwitch
    private lateinit var tilName: TextInputLayout
    private lateinit var tilDomain: TextInputLayout
    private lateinit var tilPort: TextInputLayout
    private lateinit var tilAuth: TextInputLayout
    private lateinit var tilUsername: TextInputLayout
    private lateinit var tilPassword: TextInputLayout

    private lateinit var etName: EditText
    private lateinit var etDomain: EditText
    private lateinit var etPort: EditText
    private lateinit var actvAuth: MaterialAutoCompleteTextView
    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_proxy_detail)

        val toolbar: MaterialToolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        bindViews()
        bindDropdown()
        bindButtons()
        observeForm()
        observeTest()
    }

    private fun bindViews() {
        switchEnable = findViewById(R.id.switch_enable)
        tilName = findViewById(R.id.til_name)
        tilDomain = findViewById(R.id.til_domain)
        tilPort = findViewById(R.id.til_port)
        tilAuth = findViewById(R.id.til_auth_type)
        tilUsername = findViewById(R.id.til_username)
        tilPassword = findViewById(R.id.til_password)

        etName = findViewById(R.id.et_name)
        etDomain = findViewById(R.id.et_domain)
        etPort = findViewById(R.id.et_port)
        actvAuth = findViewById(R.id.actv_auth_type)
        etUsername = findViewById(R.id.et_username)
        etPassword = findViewById(R.id.et_password)

        etName.addTextChangedListener(simpleWatcher { vm.update { it.copy(name = etName.text.toString()) } })
        etDomain.addTextChangedListener(simpleWatcher { vm.update { it.copy(domain = etDomain.text.toString()) } })
        etPort.addTextChangedListener(simpleWatcher { vm.update { it.copy(port = etPort.text.toString()) } })
        etUsername.addTextChangedListener(simpleWatcher { vm.update { it.copy(username = etUsername.text.toString()) } })
        etPassword.addTextChangedListener(simpleWatcher { vm.update { it.copy(password = etPassword.text.toString()) } })

        switchEnable.setOnCheckedChangeListener { _, checked -> vm.update { it.copy(enabled = checked) } }
    }

    private fun bindDropdown() {
        val items = resources.getStringArray(R.array.auth_types).toList()
        actvAuth.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, items))
        actvAuth.setOnItemClickListener { _, _, position, _ ->
            val type = when (items[position].lowercase()) {
                "none" -> AuthType.NONE
                "basic" -> AuthType.BASIC
                "digest" -> AuthType.DIGEST
                "ntlm" -> AuthType.NTLM
                else -> AuthType.NEGOTIATE
            }
            vm.update { it.copy(authType = type) }
            refreshAuthFields(type)
        }
    }

    private fun bindButtons() {
        findViewById<Button>(R.id.btn_test).setOnClickListener { vm.testConnection() }
        findViewById<Button>(R.id.btn_delete).setOnClickListener { confirmDelete() }
        findViewById<Button>(R.id.btn_cancel).setOnClickListener { finish() }
        findViewById<Button>(R.id.btn_save).setOnClickListener { trySave() }
    }

    private fun observeForm() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.form.collect { f ->
                    if (switchEnable.isChecked != f.enabled) switchEnable.isChecked = f.enabled
                    if (etName.text.toString() != f.name) etName.setText(f.name)
                    if (etDomain.text.toString() != f.domain) etDomain.setText(f.domain)
                    if (etPort.text.toString() != f.port) etPort.setText(f.port)
                    val desiredAuth = when (f.authType) {
                        AuthType.NONE -> "None"
                        AuthType.BASIC -> "Basic"
                        AuthType.DIGEST -> "Digest"
                        AuthType.NTLM -> "NTLM"
                        AuthType.NEGOTIATE -> "Negotiate"
                    }
                    if (actvAuth.text?.toString() != desiredAuth) actvAuth.setText(desiredAuth, false)
                    if (etUsername.text.toString() != f.username) etUsername.setText(f.username)
                    if (etPassword.text.toString() != f.password) etPassword.setText(f.password)
                    refreshAuthFields(f.authType)
                }
            }
        }
    }

    private fun refreshAuthFields(type: AuthType) {
        val needsUser = type != AuthType.NONE
        tilUsername.isVisible = needsUser
        tilPassword.isVisible = true // 可視政策改成 needsUser
    }

    private fun observeTest() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.testState.collect { st ->
                    when (st) {
                        TestState.Idle -> {}
                        TestState.Loading -> Toast.makeText(this@ProxyDetailActivity, "Testing…", Toast.LENGTH_SHORT).show()
                        is TestState.Success -> Toast.makeText(this@ProxyDetailActivity, "OK ${st.latencyMs} ms", Toast.LENGTH_SHORT).show()
                        is TestState.Error -> Toast.makeText(this@ProxyDetailActivity, st.message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun trySave() {
        if (!validate()) return
        vm.save()
        Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun validate(): Boolean {
        var ok = true
        listOf(tilName, tilDomain, tilPort, tilUsername).forEach { it.error = null }

        val name = etName.text?.toString()?.trim().orEmpty()
        val domain = etDomain.text?.toString()?.trim().orEmpty()
        val port = etPort.text?.toString()?.toIntOrNull() ?: 0
        val auth = when (actvAuth.text?.toString()?.lowercase()) {
            "basic" -> AuthType.BASIC
            "digest" -> AuthType.DIGEST
            "ntlm" -> AuthType.NTLM
            "negotiate" -> AuthType.NEGOTIATE
            else -> AuthType.NONE
        }
        val username = etUsername.text?.toString()?.trim().orEmpty()

        if (name.isBlank()) { tilName.error = getString(R.string.error_required); ok = false }
        if (domain.isBlank()) { tilDomain.error = getString(R.string.error_required); ok = false }
        if ("://" in domain) { tilDomain.error = getString(R.string.error_no_scheme); ok = false }
        if (port !in 1..65535) { tilPort.error = getString(R.string.error_port_range); ok = false }
        if (auth != AuthType.NONE && username.isBlank()) { tilUsername.error = getString(R.string.error_username_required); ok = false }
        return ok
    }

    private fun confirmDelete() {
        val view = layoutInflater.inflate(R.layout.dialog_delete_confirm, null)
        MaterialAlertDialogBuilder(this)
            .setView(view)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                vm.delete()
                Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
                finish()
            }
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_proxy_detail, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        android.R.id.home -> { finish(); true }
        R.id.action_save -> { trySave(); true }
        R.id.action_duplicate -> {
            vm.update { it.copy(id = null, name = it.name + " (copy)") }
            trySave(); true
        }
        R.id.action_set_active -> {
            Toast.makeText(this, "Set as active candidate in list.", Toast.LENGTH_SHORT).show()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun simpleWatcher(after: () -> Unit) = object : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: android.text.Editable?) { after() }
    }
}