// File: fragments/AdminReportsFragment.kt
package com.example.chatapp.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.chatapp.R
import com.example.chatapp.adapters.AdminReportAdapter
import com.example.chatapp.repositories.AdminRepository
import kotlinx.coroutines.launch

class AdminReportsFragment : Fragment() {

    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmpty: TextView

    private lateinit var adminReportAdapter: AdminReportAdapter
    private lateinit var adminRepository: AdminRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_admin_reports, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adminRepository = AdminRepository()

        initViews(view)
        setupRecyclerView()
        setupSwipeRefresh()
        loadReports()
    }

    private fun initViews(view: View) {
        swipeRefresh = view.findViewById(R.id.swipeRefresh)
        recyclerView = view.findViewById(R.id.recyclerView)
        progressBar = view.findViewById(R.id.progressBar)
        tvEmpty = view.findViewById(R.id.tvEmpty)
    }

    private fun setupRecyclerView() {
        adminReportAdapter = AdminReportAdapter(
            onResolveClick = { report ->
                showResolveDialog(report.id, report.contentType)
            },
            onRejectClick = { report ->
                showRejectDialog(report.id)
            },
            onViewClick = { report ->
                showReportDetails(report)
            }
        )

        recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = adminReportAdapter
        }
    }

    private fun setupSwipeRefresh() {
        swipeRefresh.setOnRefreshListener {
            loadReports()
        }
    }

    private fun loadReports() {
        showLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = adminRepository.getReportedContent()

            showLoading(false)

            result.onSuccess { reports ->
                if (reports.isEmpty()) {
                    showEmpty(true)
                } else {
                    showEmpty(false)
                    adminReportAdapter.submitList(reports)
                }
            }

            result.onFailure { exception ->
                Toast.makeText(
                    context,
                    "Lỗi: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showReportDetails(report: com.example.chatapp.models.ReportedContent) {
        val message = """
            Reporter: ${report.reporterName}
            Content Type: ${report.contentType}
            Content ID: ${report.contentId}
            Reason: ${report.reason}
            Description: ${report.description}
            Status: ${report.status}
            Created: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(report.createdAt))}
        """.trimIndent()

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Report Details")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showResolveDialog(reportId: String, contentType: String) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Giải quyết báo cáo")
            .setMessage("Xác nhận đã xử lý báo cáo này?\n\nBạn nên xem xét xóa nội dung bị báo cáo nếu vi phạm.")
            .setPositiveButton("Đã giải quyết") { _, _ ->
                resolveReport(reportId)
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun showRejectDialog(reportId: String) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Từ chối báo cáo")
            .setMessage("Báo cáo này không hợp lệ?")
            .setPositiveButton("Từ chối") { _, _ ->
                rejectReport(reportId)
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun resolveReport(reportId: String) {
        val adminId = adminRepository.getCurrentAdminId() ?: return

        showLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = adminRepository.resolveReport(reportId, adminId)

            showLoading(false)

            result.onSuccess {
                Toast.makeText(context, "Đã giải quyết báo cáo", Toast.LENGTH_SHORT).show()
                loadReports()
            }

            result.onFailure { exception ->
                Toast.makeText(
                    context,
                    "Lỗi: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun rejectReport(reportId: String) {
        val adminId = adminRepository.getCurrentAdminId() ?: return

        showLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = adminRepository.rejectReport(reportId, adminId)

            showLoading(false)

            result.onSuccess {
                Toast.makeText(context, "Đã từ chối báo cáo", Toast.LENGTH_SHORT).show()
                loadReports()
            }

            result.onFailure { exception ->
                Toast.makeText(
                    context,
                    "Lỗi: ${exception.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        if (isLoading) {
            if (!swipeRefresh.isRefreshing) {
                progressBar.visibility = View.VISIBLE
            }
        } else {
            progressBar.visibility = View.GONE
            swipeRefresh.isRefreshing = false
        }
    }

    private fun showEmpty(isEmpty: Boolean) {
        tvEmpty.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE

        if (isEmpty) {
            tvEmpty.text = "Không có báo cáo nào\n✅ Hệ thống đang hoạt động tốt!"
        }
    }

    override fun onResume() {
        super.onResume()
        loadReports()
    }
}