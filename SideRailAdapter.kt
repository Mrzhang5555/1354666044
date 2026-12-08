package com.atomic.workbench.ui

import android.view.LayoutInflater
import android.view.SurfaceHolder
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.atomic.workbench.databinding.ItemSideWindowBinding
import com.atomic.workbench.model.AppSession

class SideRailAdapter(
    private val sessions: List<AppSession>,
    private val onSurfaceAvailable: (AppSession, SurfaceHolder, Int, Int) -> Unit,
    private val onSessionClicked: (AppSession) -> Unit
) : RecyclerView.Adapter<SideRailAdapter.SideViewHolder>() {

    inner class SideViewHolder(val binding: ItemSideWindowBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SideViewHolder {
        val binding = ItemSideWindowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SideViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SideViewHolder, position: Int) {
        val session = sessions[position]
        holder.binding.tvSideAppName.text = session.appName

        holder.binding.sideSurfaceView.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(sh: SurfaceHolder) {
                onSurfaceAvailable(
                    session,
                    sh,
                    holder.binding.sideSurfaceView.width.coerceAtLeast(360),
                    holder.binding.sideSurfaceView.height.coerceAtLeast(640)
                )
            }

            override fun surfaceChanged(sh: SurfaceHolder, format: Int, w: Int, h: Int) {
                onSurfaceAvailable(session, sh, w, h)
            }

            override fun surfaceDestroyed(sh: SurfaceHolder) {}
        })

        holder.binding.root.setOnClickListener {
            onSessionClicked(session)
        }
    }

    override fun getItemCount(): Int = sessions.size
}
