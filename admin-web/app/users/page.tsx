"use client";

import React, { useEffect, useState } from "react";
import { collection, onSnapshot, doc, updateDoc, deleteDoc } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Check, X, Trash2, Shield, User, FileText, ExternalLink } from "lucide-react";

interface UserRecord {
  uid: string;
  fullName?: string;
  email?: string;
  role?: string;
  isApproved?: boolean;
  approvalStatus?: string;
  approvalDocumentUrl?: string;
  approvalNotes?: string;
  orgName?: string;
  orgPhone?: string;
}

export default function UsersPage() {
  const { user: currentUser, isAdmin, loading } = useAuth();
  const router = useRouter();
  const [users, setUsers] = useState<UserRecord[]>([]);
  const [activeTab, setActiveTab] = useState<"all" | "pending">("all");
  const [deleteModalUser, setDeleteModalUser] = useState<UserRecord | null>(null);

  useEffect(() => {
    if (!loading && (!currentUser || !isAdmin)) {
      router.push("/login");
    }
  }, [currentUser, isAdmin, loading, router]);

  useEffect(() => {
    if (!currentUser || !isAdmin) return;

    const unsub = onSnapshot(collection(db, "users"), (snapshot) => {
      const list: UserRecord[] = [];
      snapshot.forEach((docSnap) => {
        list.push({ uid: docSnap.id, ...docSnap.data() });
      });
      setUsers(list);
    });

    return () => unsub();
  }, [currentUser, isAdmin]);

  const handleApproveOrganizer = async (uid: string) => {
    try {
      await updateDoc(doc(db, "users", uid), {
        isApproved: true,
        approvalStatus: "approved",
      });
    } catch (err) {
      console.error(err);
      alert("Failed to approve organizer.");
    }
  };

  const handleRejectOrganizer = async (uid: string) => {
    try {
      await updateDoc(doc(db, "users", uid), {
        isApproved: false,
        approvalStatus: "rejected",
      });
    } catch (err) {
      console.error(err);
      alert("Failed to reject organizer.");
    }
  };

  const handleDeleteUser = async () => {
    if (!deleteModalUser) return;
    try {
      await deleteDoc(doc(db, "users", deleteModalUser.uid));
      setDeleteModalUser(null);
    } catch (err) {
      console.error(err);
      alert("Failed to delete user document.");
    }
  };

  const pendingOrganizers = users.filter(
    (u) => u.role === "Organizer" && u.isApproved !== true
  );

  const displayedUsers = activeTab === "pending" ? pendingOrganizers : users;

  if (loading) return <div className="text-zinc-400">Loading user list...</div>;

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-3xl font-bold text-white tracking-tight">Manage Users & Organizers</h1>
        <p className="text-zinc-400 mt-1">Review accounts and verify organizer requests</p>
      </div>

      {/* Tabs */}
      <div className="flex gap-4 border-b border-zinc-800 pb-3">
        <button
          onClick={() => setActiveTab("all")}
          className={`pb-2 font-semibold text-sm transition border-b-2 ${
            activeTab === "all"
              ? "border-[#D35400] text-white"
              : "border-transparent text-zinc-400 hover:text-white"
          }`}
        >
          All Accounts ({users.length})
        </button>
        <button
          onClick={() => setActiveTab("pending")}
          className={`pb-2 font-semibold text-sm transition border-b-2 ${
            activeTab === "pending"
              ? "border-[#D35400] text-white"
              : "border-transparent text-zinc-400 hover:text-white"
          }`}
        >
          Pending Organizers ({pendingOrganizers.length})
        </button>
      </div>

      {/* User Cards List */}
      <div className="space-y-4">
        {displayedUsers.length === 0 ? (
          <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-8 text-center text-zinc-400">
            {activeTab === "pending" ? "No pending organizer verification requests." : "No users found."}
          </div>
        ) : (
          displayedUsers.map((u) => {
            const isOrganizerPending = u.role === "Organizer" && u.isApproved !== true;
            return (
              <div
                key={u.uid}
                className={`bg-[#1E1E1E] border rounded-2xl p-6 transition ${
                  isOrganizerPending ? "border-amber-500/50" : "border-zinc-800"
                }`}
              >
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                  <div className="space-y-1">
                    <div className="flex items-center gap-3">
                      <h2 className="text-lg font-bold text-white">{u.fullName || "Unnamed User"}</h2>
                      {/* Role Badge */}
                      <span
                        className={`text-xs px-2.5 py-1 rounded-lg font-semibold uppercase ${
                          u.role === "admin"
                            ? "bg-red-500/20 text-red-400 border border-red-500/30"
                            : u.role === "Organizer"
                            ? u.isApproved
                              ? "bg-emerald-500/20 text-emerald-400 border border-emerald-500/30"
                              : "bg-amber-500/20 text-amber-400 border border-amber-500/30"
                            : "bg-blue-500/20 text-blue-400 border border-blue-500/30"
                        }`}
                      >
                        {u.role === "Organizer"
                          ? u.isApproved
                            ? "Approved Organizer"
                            : "Pending Organizer"
                          : u.role || "Attendee"}
                      </span>
                    </div>
                    <p className="text-sm text-zinc-400">{u.email || "No email provided"}</p>
                  </div>

                  {/* Top Actions */}
                  <div className="flex items-center gap-3">
                    <button
                      onClick={() => setDeleteModalUser(u)}
                      className="p-2.5 bg-red-500/10 hover:bg-red-500/20 text-red-400 rounded-xl transition"
                      title="Delete User"
                    >
                      <Trash2 className="w-5 h-5" />
                    </button>
                  </div>
                </div>

                {/* Organizer Verification Details */}
                {u.role === "Organizer" && (
                  <div className="mt-4 pt-4 border-t border-zinc-800/80 space-y-3">
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-sm text-zinc-300">
                      {u.orgName && (
                        <div>
                          <span className="text-zinc-500 text-xs font-semibold uppercase">Org Name: </span>
                          <span className="font-semibold text-white">{u.orgName}</span>
                        </div>
                      )}
                      {u.orgPhone && (
                        <div>
                          <span className="text-zinc-500 text-xs font-semibold uppercase">Org Phone: </span>
                          <span className="font-semibold text-white">{u.orgPhone}</span>
                        </div>
                      )}
                    </div>

                    {u.approvalNotes && (
                      <div className="bg-[#161616] p-3 rounded-xl text-xs text-zinc-300">
                        <span className="text-zinc-500 font-semibold block mb-1">Submitted Explanation:</span>
                        {u.approvalNotes}
                      </div>
                    )}

                    {/* Verification Image Preview */}
                    {u.approvalDocumentUrl && (
                      <div>
                        <span className="text-xs text-zinc-400 font-semibold mb-2 block">
                          Submitted Verification Document:
                        </span>
                        <a
                          href={u.approvalDocumentUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="inline-block relative group rounded-xl overflow-hidden border border-zinc-700"
                        >
                          <img
                            src={u.approvalDocumentUrl}
                            alt="Verification Document"
                            className="max-h-48 object-cover rounded-xl"
                          />
                          <div className="absolute inset-0 bg-black/50 opacity-0 group-hover:opacity-100 transition flex items-center justify-center text-white text-xs font-semibold gap-1">
                            <ExternalLink className="w-4 h-4" /> Open Full Image
                          </div>
                        </a>
                      </div>
                    )}

                    {/* Pending Actions */}
                    {isOrganizerPending && (
                      <div className="flex gap-3 pt-2">
                        <button
                          onClick={() => handleApproveOrganizer(u.uid)}
                          className="flex items-center gap-2 px-4 py-2 bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-semibold rounded-xl transition"
                        >
                          <Check className="w-4 h-4" /> Approve Organizer
                        </button>
                        <button
                          onClick={() => handleRejectOrganizer(u.uid)}
                          className="flex items-center gap-2 px-4 py-2 bg-red-600/20 hover:bg-red-600/30 text-red-400 border border-red-500/30 text-sm font-semibold rounded-xl transition"
                        >
                          <X className="w-4 h-4" /> Reject Request
                        </button>
                      </div>
                    )}
                  </div>
                )}
              </div>
            );
          })
        )}
      </div>

      {/* Delete User Modal */}
      {deleteModalUser && (
        <div className="fixed inset-0 bg-black/80 flex items-center justify-center p-4 z-50">
          <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-6 max-w-sm w-full space-y-4">
            <h3 className="text-lg font-bold text-white">Confirm User Deletion</h3>
            <p className="text-sm text-zinc-400">
              Are you sure you want to delete the user record for{" "}
              <span className="text-white font-semibold">{deleteModalUser.fullName || deleteModalUser.email}</span>?
            </p>
            <div className="flex gap-3 pt-2">
              <button
                onClick={handleDeleteUser}
                className="flex-1 py-2.5 bg-red-600 hover:bg-red-700 text-white text-sm font-semibold rounded-xl transition"
              >
                Delete Account
              </button>
              <button
                onClick={() => setDeleteModalUser(null)}
                className="flex-1 py-2.5 bg-zinc-800 hover:bg-zinc-700 text-zinc-300 text-sm font-semibold rounded-xl transition"
              >
                Cancel
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
