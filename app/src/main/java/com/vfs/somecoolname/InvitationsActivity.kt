package com.vfs.somecoolname

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class InvitationsActivity : AppCompatActivity() {
    val inviteList = mutableListOf<Invitation>()
    val inviteKeys = mutableListOf<String>()
    lateinit var recyclerView: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {

         // To store the specific groupId for deletion    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_invitations)

        recyclerView = findViewById(R.id.invitesRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        loadInvitations()
    }
    private fun loadInvitations() {
        val userEmail = FirebaseAuth.getInstance().currentUser?.email ?: return
        val encodedEmail = userEmail.replace(".", ",")
        val ref =
            FirebaseDatabase.getInstance().getReference("invites").child(encodedEmail)

        ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                inviteList.clear()
                inviteKeys.clear()
                for (data in snapshot.children) {
                    val invite = data.getValue(Invitation::class.java)
                    if (invite != null) {
                        inviteList.add(invite)
                        inviteKeys.add(data.key!!)
                    }
                }
                setupAdapter()
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun setupAdapter() {
        recyclerView.adapter = object : RecyclerView.Adapter<InviteViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InviteViewHolder {
                val v = LayoutInflater.from(parent.context).inflate(R.layout.invitation_row, parent, false)
                return InviteViewHolder(v)
            }

            override fun onBindViewHolder(holder: InviteViewHolder, position: Int) {
                val invite = inviteList[position]
                holder.fromTv.text = "From: ${invite.senderEmail}"
                holder.groupTv.text = "Join: ${invite.groupName}"

                holder.acceptBtn.setOnClickListener { handleAccept(invite) }
                holder.rejectBtn.setOnClickListener { handleReject(invite.groupId) }
            }

            override fun getItemCount() = inviteList.size
        }
    }

    private fun handleAccept(invite: Invitation) {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val db = FirebaseDatabase.getInstance()

        // 1. Add current user's UID to the group's members list
        db.getReference("groups")
            .child(invite.groupId)
            .child("members")
            .child(user.uid)
            .setValue(true)
            .addOnSuccessListener {
                // 2. Remove the invite record after successful joining
                handleReject(invite.groupId)
                Toast.makeText(this, "Joined ${invite.groupName}!", Toast.LENGTH_SHORT).show()
            }
    }
//    private fun handleAccept(invite: Invitation) {
//        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
//        val db = FirebaseDatabase.getInstance()
//
//        // 1. Add user to the group members
//        db.getReference("groups").child(invite.groupId)
//            .child("members").child(uid).setValue(true)
//            .addOnSuccessListener {
//                // 2. Delete the invite
//                handleReject(invite.groupId)
//                Toast.makeText(this, "Accepted!", Toast.LENGTH_SHORT).show()
//            }
//    }

    private fun handleReject(groupId: String) {
        val userEmail = FirebaseAuth.getInstance().currentUser?.email ?: return
        val encodedEmail = userEmail.replace(".", ",")
        FirebaseDatabase.getInstance().getReference("invites")
            .child(encodedEmail).child(groupId).removeValue()
    }

    class InviteViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val fromTv: TextView = v.findViewById(R.id.inviteFromTv)
        val groupTv: TextView = v.findViewById(R.id.inviteGroupTv)
        val acceptBtn: Button = v.findViewById(R.id.acceptBtn)
        val rejectBtn: Button = v.findViewById(R.id.rejectBtn)
    }
}