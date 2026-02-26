package com.vfs.somecoolname

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class GroupsActivity : AppCompatActivity(), GroupListener {

    lateinit var groupAdapter: GroupsAdapter

    private lateinit var auth: FirebaseAuth
    private lateinit var db: DatabaseReference
    private var groupsListener: ValueEventListener? = null

    private val groupKeys: MutableList<String> = mutableListOf()

//    val userUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
//    val groupsQuery = FirebaseDatabase.getInstance().getReference("groups")
//        .orderByChild("members/$userUid")
//        .equalTo(true)



    override fun onStart() {
        super.onStart()
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        attachGroupsListener()
    }

    override fun onStop() {
        super.onStop()

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null && groupsListener != null) {
            db.child("groups").child(uid).removeEventListener(groupsListener!!)
        }
        groupsListener = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.groups_layout)

        auth = FirebaseAuth.getInstance()
        db = FirebaseDatabase.getInstance().reference

        val groupsRv = findViewById<RecyclerView>(R.id.groupsRecyclerView_id)
        groupsRv.layoutManager = LinearLayoutManager(this)

        groupAdapter = GroupsAdapter(this)
        groupsRv.adapter = groupAdapter

        AppData.groups = mutableListOf()
        groupAdapter.notifyDataSetChanged()

        val notificationsBtn = findViewById<Button>(R.id.notificationsBtn)

        notificationsBtn.setOnClickListener {
            val intent = Intent(this, InvitationsActivity::class.java)
            startActivity(intent)
        }
    }
    private fun attachGroupsListener() {
        val user = auth.currentUser ?: return    // Query groups where the current user's UID exists in the members map
        val groupsQuery = FirebaseDatabase.getInstance().getReference("groups/groupId")
            .orderByChild("members/${user.uid}")
           .equalTo(true)

        groupsQuery.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val sharedGroups = mutableListOf<Group>()
                for (data in snapshot.children) {
                    val group = data.getValue(Group::class.java)
                    group?.let { sharedGroups.add(it) }
                }
                // Update your adapter with sharedGroups
                AppData.groups = sharedGroups
                groupAdapter.notifyDataSetChanged()
            }


            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@GroupsActivity, "Failed to load: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

//    private fun attachGroupsListener() {
//        val uid = auth.currentUser?.uid ?: return
//        val groupsRef = db.child("groups").child(uid)
//
////        groupsQuery.addValueEventListener(object : ValueEventListener {
////            override fun onDataChange(snapshot: DataSnapshot) {
////                val sharedGroups = mutableListOf<Group>()
////                for (data in snapshot.children) {
////                    val group = data.getValue(Group::class.java)
////                    group?.let { sharedGroups.add(it) }
////                }
////                // Update your AppData.groups and notify adapter
////                AppData.groups = sharedGroups
////                groupAdapter.notifyDataSetChanged()
////            }
////            override fun onCancelled(error: DatabaseError) {}
////        })
//        if (groupsListener != null) return
//
//        groupsListener = object : ValueEventListener {
//            override fun onDataChange(snapshot: DataSnapshot) {
//                val newGroups = mutableListOf<Group>()
//                val newKeys = mutableListOf<String>()
//
//                for (groupSnap in snapshot.children) {
//                    val key = groupSnap.key ?: continue
//                    val name = groupSnap.child("name").getValue(String::class.java) ?: continue
//
//                    val tasks = mutableListOf<Task>()
//                    val tasksSnap = groupSnap.child("tasks")
//                    for (taskSnap in tasksSnap.children) {
//                        val taskName = taskSnap.child("name").getValue(String::class.java) ?: continue
//                        val completed = taskSnap.child("completed").getValue(Boolean::class.java) ?: false
//                        tasks.add(Task(taskName, completed))
//                    }
//                    val members = mutableMapOf<String, Boolean>()
//                    members[uid] = true;
//                    newKeys.add(key)
//                    newGroups.add(Group(
//                        id = uid,
//                        name = name,
//                        ownerId = uid,
//                        members = members,
//                        tasks = mutableListOf()))
//                }
//
//                groupKeys.clear()
//                groupKeys.addAll(newKeys)
//
//                AppData.groups = newGroups
//                groupAdapter.notifyDataSetChanged()
//            }
//
//            override fun onCancelled(error: DatabaseError) {
//
//            }
//        }
//
//        groupsRef.addValueEventListener(groupsListener as ValueEventListener)
//    }

    fun addNewGroup(v: View) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("New Group")
        builder.setMessage("Enter the name of the new group:")

        val input = EditText(this)
        builder.setView(input)

        builder.setPositiveButton("Add") { _, _ ->
            val name = input.text.toString().trim()
            if (name.isEmpty()) return@setPositiveButton

            val uid = auth.currentUser?.uid ?: return@setPositiveButton
//            val groupsRef = db.child("groups").child(uid)
            val groupsRef = db.child("groups")

            val newGroupRef = groupsRef.push()
            val members = mutableMapOf<String, Boolean>()
            members[uid] = true;
            val newGroup = Group(
                id = uid,
                name = name,
                ownerId = uid,
                members = members,
                tasks = mutableListOf()
            )

            newGroupRef.setValue(newGroup)
        }

        builder.setNegativeButton("Cancel") { _, _ -> }

        builder.show()
    }

    override fun groupLongClicked(index: Int) {
        if (index < 0 || index >= groupKeys.size) return

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Delete this group?")
        builder.setMessage("Are you sure you want to delete this group?")

        builder.setPositiveButton("Delete") { _, _ ->
            val uid = auth.currentUser?.uid ?: return@setPositiveButton
            val groupId = groupKeys[index]

            db.child("groups").child(uid).child(groupId).removeValue()
        }

        builder.setNegativeButton("Cancel") { _, _ -> }

        builder.show()
    }

    override fun groupClicked(index: Int) {
        val intent = Intent(this, TasksActivity::class.java)
        intent.putExtra("index", index)
        intent.putExtra("groupId", groupKeys[index])
        intent.putExtra("groupName", AppData.groups[index].name)
        startActivity(intent)
    }

//    fun sendInvite(recipientEmail: String, group: Group) {
//        // Firebase keys can't have dots, so we encode the email
//        val encodedEmail = recipientEmail.replace(".", ",")
//        val inviteData = mapOf(
//            "groupId" to group.id,
//            "groupName" to group.name,
//            "senderEmail" to auth.currentUser?.email
//        )
//
//        FirebaseDatabase.getInstance().getReference("invites")
//            .child(encodedEmail)
//            .child(group.id)
//            .setValue(inviteData)
//            .addOnSuccessListener {
//                Toast.makeText(this, "Invite sent!", Toast.LENGTH_SHORT).show()
//            }
//    }

//    fun acceptInvite(inviteGroupId: String) {
//        val userUid = FirebaseAuth.getInstance().currentUser?.uid ?: return
//        val groupRef = FirebaseDatabase.getInstance().getReference("groups").child(inviteGroupId)
//
//        // Add current user to the members list of the group
//        groupRef.child("members").child(userUid).setValue(true).addOnSuccessListener {
//            // Delete the invite after accepting
//            val encodedEmail = auth.currentUser?.email?.replace(".", ",") ?: ""
//            FirebaseDatabase.getInstance().getReference("invites")
//                .child(encodedEmail).child(inviteGroupId).removeValue()
//
//            Toast.makeText(this, "Joined Group!", Toast.LENGTH_SHORT).show()
//        }
//    }
    // Add this method inside the GroupsActivity class
    fun logoutUser(view: View) {
        // 1. Sign out from Firebase
        auth.signOut()

        // 2. Navigate back to LoginActivity
        val intent = Intent(this, LoginActivity::class.java)// 3. Clear the activity task so the user can't go back to GroupsActivity with the back button
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish() // Close the current activity
    }
}