package com.example.testuiflow

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.PopupMenu
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.testuiflow.model.ApplyState
import com.example.testuiflow.model.ProxyProfile
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class ProxyListActivity : AppCompatActivity(), ProxyProfileAdapter.Listener {

    // ★ 用 Room 版 Repository 建立 ViewModel
    private val vm: ProxyListViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return ProxyListViewModel(ServiceLocator.repo) as T
            }
        }
    }

    private lateinit var adapter: ProxyProfileAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_proxy_list)

        // Toolbar
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        // Views
        val rv = findViewById<RecyclerView>(R.id.rv_profiles)
        val tilSearch = findViewById<TextInputLayout>(R.id.til_search)
        val etSearch = findViewById<EditText>(R.id.et_search)
        val btnApply = findViewById<Button>(R.id.btn_apply_active)
        val fab = findViewById<com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton>(R.id.fab_add)

        // Adapter
        adapter = ProxyProfileAdapter(this)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        // 搜尋
        etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) {}
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                vm.query.value = s?.toString().orEmpty()
            }
        })

        // 新增
        fab.setOnClickListener {
            startActivity(ProxyDetailActivity.intent(this, null))
        }

        // 套用 Active（先跳確認）
        btnApply.setOnClickListener { showApplyConfirmDialog() }

        // 收集 Flow（Room 版）
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.profiles.collect {
                        list -> adapter.submitList(list)
                    }
                }
                launch {
                    vm.activeCandidateId.collect { id -> adapter.activeCandidateId = id }
                }
                launch {
                    // 顯示目前套用中的名稱（從 DB 來）
                    vm.appliedActiveId.collect { id ->
                        findViewById<TextView>(R.id.tv_applied).text =
                            getString(R.string.label_currently_applied) + " " + (nameOf(id) ?: "—")
                        // 若一開始沒有候選，讓候選跟已套用對齊一次（可選）
                        if (vm.activeCandidateId.value == null && id != null) {
                            vm.onRadioSelected(id)
                        }
                    }
                }
                launch {
                    vm.applyState.collect { state ->
                        when (state) {
                            ApplyState.Idle -> Unit
                            ApplyState.Loading ->
                                Snackbar.make(rv, "Applying…", Snackbar.LENGTH_SHORT).show()
                            is ApplyState.Success ->
                                Snackbar.make(rv, "Applied", Snackbar.LENGTH_SHORT).show()
                            is ApplyState.Error ->
                                Snackbar.make(rv, state.message, Snackbar.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }

    private fun nameOf(id: String?): String? =
        adapter.currentList.firstOrNull { it.id == id }?.name

    private fun showApplyConfirmDialog() {
        val targetId = vm.activeCandidateId.value
        val item = adapter.currentList.firstOrNull { it.id == targetId }
        if (item == null) {
            Snackbar.make(findViewById(R.id.rv_profiles), "Please select a profile.", Snackbar.LENGTH_SHORT).show()
            return
        }
        val view = layoutInflater.inflate(R.layout.dialog_apply_proxy, null)
        view.findViewById<TextView>(R.id.tv_apply_summary).text =
            "將套用：${item.name}\n${item.domain}:${item.port} (${item.authType})\nusername: ${item.username ?: "—"}"

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setView(view)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_apply_active) { _, _ -> vm.applyActive() }
            .show()
    }

    // Adapter callbacks
    override fun onRadioSelected(item: ProxyProfile) { vm.onRadioSelected(item.id) }
    override fun onToggleEnabled(item: ProxyProfile, enabled: Boolean) { vm.onToggleEnabled(item.id, enabled) }
    override fun onOverflow(anchor: View, item: ProxyProfile) {
        PopupMenu(this, anchor).apply {
            menuInflater.inflate(R.menu.menu_proxy_item_overflow, menu)
            setOnMenuItemClickListener {
                when (it.itemId) {
                    R.id.action_edit -> {
                        startActivity(ProxyDetailActivity.intent(this@ProxyListActivity, item.id))
                    }
                    R.id.action_duplicate -> vm.duplicate(item)
                    R.id.action_delete -> vm.delete(item.id)
                }
                true
            }
            show()
        }
    }

    // Toolbar menu（如需）
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_proxy_list, menu)
        return true
    }
    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_settings -> { Snackbar.make(findViewById(R.id.rv_profiles), "Settings clicked", Snackbar.LENGTH_SHORT).show(); true }
        else -> super.onOptionsItemSelected(item)
    }
}
