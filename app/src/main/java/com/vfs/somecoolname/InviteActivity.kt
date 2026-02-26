package com.vfs.somecoolname

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class InviteActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_invite)

        val groupId = intent.getStringExtra("groupId") ?: ""
        val groupName = intent.getStringExtra("groupName") ?: ""

        findViewById<TextView>(R.id.inviteGroupNameTv).text = "Group: $groupName"

        val emailEt = findViewById<EditText>(R.id.inviteEmailEt)
        val sendBtn = findViewById<Button>(R.id.sendInviteBtn)

        sendBtn.setOnClickListener {
            val email = emailEt.text.toString().trim()
            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter an email", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            sendInvite(email, groupId, groupName)
        }
    }

    private fun sendInvite(recipientEmail: String, groupId: String, groupName: String) {
        val senderEmail = FirebaseAuth.getInstance().currentUser?.email ?: "A user"

        // Encode email: user@gmail.com -> user@gmail,com
        val encodedEmail = recipientEmail.replace(".", ",")

        val inviteData = mapOf(
            "groupId" to groupId,
            "groupName" to groupName,
            "senderEmail" to senderEmail
        )

        FirebaseDatabase.getInstance().getReference("invites")
            .child(encodedEmail)
            .child(groupId) // Use groupId as key to prevent duplicate invites to same group
            .setValue(inviteData)
            .addOnSuccessListener {
                Toast.makeText(this, "Invite sent!", Toast.LENGTH_SHORT).show()
                finish()
            }
    }
//    private fun sendInvite(recipientEmail: String, groupId: String, groupName: String) {
//        val auth = FirebaseAuth.getInstance()
//        val senderEmail = auth.currentUser?.email ?: "Someone"
//
//        // Firebase keys cannot contain '.' so we replace them with ','
//        val encodedEmail = recipientEmail.replace(".", ",")
//
//        val inviteData = mapOf(
//            "groupId" to groupId,
//            "groupName" to groupName,
//            "senderEmail" to senderEmail
//        )
//
//        // Path: invites / encoded_email / groupId
//        FirebaseDatabase.getInstance().getReference("invites")
//            .child(encodedEmail)
//            .child(groupId)
//            .setValue(inviteData)
//            .addOnSuccessListener {
//                Toast.makeText(this, "Invite sent to $recipientEmail", Toast.LENGTH_SHORT).show()
//                finish() // Close activity and go back
//            }
//            .addOnFailureListener {
//                Toast.makeText(this, "Failed to send invite", Toast.LENGTH_SHORT).show()
//            }
//    }
}