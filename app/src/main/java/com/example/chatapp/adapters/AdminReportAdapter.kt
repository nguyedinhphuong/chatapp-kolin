package com.example.chatapp.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.chatapp.R
import com.example.chatapp.models.ReportedContent
import java.text.SimpleDateFormat
import java.util.*

class AdminReportAdapter(
    private val onResolveClick: (ReportedContent) -> Unit = {},
    private val onRejectClick: (ReportedContent) -> Unit = {},
    private val onViewClick: (ReportedContent) -> Unit = {}
) : ListAdapter<ReportedContent, AdminReportAdapter.ViewHolder>(ReportDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_report, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvReporter: TextView = itemView.findViewById(R.id.tvReporter)
        private val tvContentType: TextView = itemView.findViewById(R.id.tvContentType)
        private val tvReason: TextView = itemView.findViewById(R.id.tvReason)
        private val tvDescription: TextView = itemView.findViewById(R.id.tvDescription)
        private val tvCreatedAt: TextView = itemView.findViewById(R.id.tvCreatedAt)
        private val btnView: Button = itemView.findViewById(R.id.btnView)
        private val btnResolve: Button = itemView.findViewById(R.id.btnResolve)
        private val btnReject: Button = itemView.findViewById(R.id.btnReject)

        fun bind(report: ReportedContent) {
            tvReporter.text = "Reported by: ${report.reporterName}"
            tvContentType.text = "Type: ${report.contentType.uppercase()}"
            tvReason.text = report.reason
            tvDescription.text = report.description

            tvCreatedAt.text = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                .format(Date(report.createdAt))

            btnView.setOnClickListener { onViewClick(report) }
            btnResolve.setOnClickListener { onResolveClick(report) }
            btnReject.setOnClickListener { onRejectClick(report) }
        }
    }

    class ReportDiffCallback : DiffUtil.ItemCallback<ReportedContent>() {
        override fun areItemsTheSame(oldItem: ReportedContent, newItem: ReportedContent): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ReportedContent, newItem: ReportedContent): Boolean {
            return oldItem == newItem
        }
    }
}