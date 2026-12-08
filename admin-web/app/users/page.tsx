"use client";

import React, { useEffect, useState } from "react";
import { collection, onSnapshot, doc, updateDoc, deleteDoc } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Check, X, Trash2, Search, Filter, Eye, AlertCircle, ExternalLink, Shield, User, Building, Phone, Mail } from "lucide-react";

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
  const [searchTerm, setSearchTerm] = useState("");
  const [roleFilter, setRoleFilter] = useState<string>("ALL");
  const [statusFilter, setStatusFilter] = useState<string>("ALL");

  const [selectedUserDetail, setSelectedUserDetail] = useState<UserRecord | null>(null);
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
      if (selectedUserDetail?.uid === uid) {
        setSelectedUserDetail((prev) => prev ? { ...prev, isApproved: true, approvalStatus: "approved" } : null);
      }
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
      if (selectedUserDetail?.uid === uid) {
        setSelectedUserDetail((prev) => prev ? { ...prev, isApproved: false, approvalStatus: "rejected" } : null);
      }
    } catch (err) {
      console.error(err);
      alert("Failed to reject organizer.");
    }
  };

  const handleDeleteUser = async () => {
    if (!deleteModalUser) return;
    try {
      await deleteDoc(doc(db, "users", deleteModalUser.uid));
      if (selectedUserDetail?.uid === deleteModalUser.uid) {
        setSelectedUserDetail(null);
      }
      setDeleteModalUser(null);
    } catch (err) {
      console.error(err);
      alert("Failed to delete user document.");
    }
  };

  // Filtering Logic
  const filteredUsers = users.filter((u) => {
    const matchesSearch =
      (u.fullName || "").toLowerCase().includes(searchTerm.toLowerCase()) ||
      (u.email || "").toLowerCase().includes(searchTerm.toLowerCase()) ||
      (u.orgName || "").toLowerCase().includes(searchTerm.toLowerCase());

    const matchesRole =
      roleFilter === "ALL" ||
      (roleFilter === "ORGANIZER" && u.role === "Organizer") ||
      (roleFilter === "ATTENDEE" && (u.role === "Attendee" || !u.role)) ||
      (roleFilter === "ADMIN" && u.role === "admin");

    const matchesStatus =
      statusFilter === "ALL" ||
      (statusFilter === "PENDING" && u.role === "Organizer" && u.isApproved !== true) ||
      (statusFilter === "APPROVED" && u.role === "Organizer" && u.isApproved === true) ||
      (statusFilter === "REJECTED" && u.role === "Organizer" && u.approvalStatus === "rejected");

    return matchesSearch && matchesRole && matchesStatus;
  });

  if (loading) return <div className="text-zinc-400">Loading user database...</div>;

  return (
    <div className="space-y-8">
      {/* Header */}
      <div>
        <h1 className="text-3xl font-bold text-white tracking-tight">User & Organizer Management</h1>
        <p className="text-zinc-400 mt-1">Search, filter, view details, and manage account permissions</p>
      </div>

      {/* Search and Filters Bar */}
      <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-4 flex flex-col md:flex-row gap-4 justify-between items-center">
        {/* Search Input */}
        <div className="relative w-full md:w-96">
          <Search className="w-5 h-5 absolute left-3.5 top-1/2 -translate-y-1/2 text-zinc-400" />
          <input
            type="text"
            placeholder="Search by name, email, or org..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="w-full pl-10 pr-4 py-2.5 bg-[#161616] border border-zinc-800 rounded-xl text-white text-sm focus:outline-none focus:border-[#D35400] transition"
          />
        </div>

        {/* Filter Dropdowns */}
        <div className="flex flex-wrap items-center gap-3 w-full md:w-auto">
          <div className="flex items-center gap-2">
            <Filter className="w-4 h-4 text-zinc-400" />
            <span className="text-xs text-zinc-400 font-semibold uppercase">Role:</span>
            <select
              value={roleFilter}
              onChange={(e) => setRoleFilter(e.target.value)}
              className="bg-[#161616] border border-zinc-800 text-white text-sm rounded-xl px-3 py-2 focus:outline-none focus:border-[#D35400]"
            >
              <option value="ALL">All Roles</option>
              <option value="ATTENDEE">Attendees</option>
              <option value="ORGANIZER">Organizers</option>
              <option value="ADMIN">Admins</option>
            </select>
          </div>

          <div className="flex items-center gap-2">
            <span className="text-xs text-zinc-400 font-semibold uppercase">Status:</span>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="bg-[#161616] border border-zinc-800 text-white text-sm rounded-xl px-3 py-2 focus:outline-none focus:border-[#D35400]"
            >
              <option value="ALL">All Statuses</option>
              <option value="PENDING">Pending Organizers</option>
              <option value="APPROVED">Approved Organizers</option>
              <option value="REJECTED">Rejected Organizers</option>
            </select>
          </div>
        </div>
      </div>

      {/* Users Data Table */}
      <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl overflow-hidden shadow-xl">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm text-zinc-300">
            <thead className="bg-[#161616] text-xs uppercase font-semibold text-zinc-400 border-b border-zinc-800">
              <tr>
                <th className="px-6 py-4">User</th>
                <th className="px-6 py-4">Role</th>
                <th className="px-6 py-4">Verification Files Sent</th>
                <th className="px-6 py-4">Status</th>
                <th className="px-6 py-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zinc-800/60">
              {filteredUsers.length === 0 ? (
                <tr>
                  <td colSpan={5} className="px-6 py-12 text-center text-zinc-500">
                    No users match your criteria.
                  </td>
                </tr>
              ) : (
                filteredUsers.map((u) => {
                  const isOrganizer = u.role === "Organizer";
                  const isPending = isOrganizer && u.isApproved !== true;
                  const hasVerification = Boolean(
                    u.approvalDocumentUrl || (u.approvalNotes && u.approvalNotes.trim().length > 0)
                  );

                  return (
                    <tr key={u.uid} className="hover:bg-zinc-800/40 transition">
                      {/* Name & Email */}
                      <td className="px-6 py-4">
                        <div className="font-semibold text-white">{u.fullName || "Unnamed User"}</div>
                        <div className="text-xs text-zinc-400">{u.email || "No email"}</div>
                      </td>

                      {/* Role Badge */}
                      <td className="px-6 py-4">
                        <span
                          className={`inline-block px-2.5 py-1 rounded-lg text-xs font-semibold uppercase ${
                            u.role === "admin"
                              ? "bg-red-500/20 text-red-400 border border-red-500/30"
                              : isOrganizer
                              ? "bg-purple-500/20 text-purple-400 border border-purple-500/30"
                              : "bg-blue-500/20 text-blue-400 border border-blue-500/30"
                          }`}
                        >
                          {u.role || "Attendee"}
                        </span>
                      </td>

                      {/* Verification Status */}
                      <td className="px-6 py-4">
                        {isOrganizer ? (
                          hasVerification ? (
                            <span className="text-xs text-emerald-400 font-semibold bg-emerald-500/10 px-2.5 py-1 rounded-lg border border-emerald-500/20">
                              Yes (Files Attached)
                            </span>
                          ) : (
                            <span className="text-xs text-amber-400 font-semibold bg-amber-500/10 px-2.5 py-1 rounded-lg border border-amber-500/20">
                              No Files Sent Yet
                            </span>
                          )
                        ) : (
                          <span className="text-xs text-zinc-500">N/A</span>
                        )}
                      </td>

                      {/* Status */}
                      <td className="px-6 py-4">
                        {isOrganizer ? (
                          u.isApproved ? (
                            <span className="text-xs font-semibold text-emerald-400">Approved</span>
                          ) : u.approvalStatus === "rejected" ? (
                            <span className="text-xs font-semibold text-red-400">Rejected</span>
                          ) : (
                            <span className="text-xs font-semibold text-amber-400">Pending Review</span>
                          )
                        ) : (
                          <span className="text-xs font-semibold text-zinc-400">Active</span>
                        )}
                      </td>

                      {/* Actions */}
                      <td className="px-6 py-4 text-right space-x-2">
                        <button
                          onClick={() => setSelectedUserDetail(u)}
                          className="p-2 bg-zinc-800 hover:bg-zinc-700 text-zinc-200 rounded-lg transition inline-flex items-center gap-1 text-xs font-semibold"
                          title="View Detail"
                        >
                          <Eye className="w-4 h-4 text-[#D35400]" /> Details
                        </button>

                        {/* Approve Button (Disabled if no verification files sent) */}
                        {isPending && (
                          <button
                            onClick={() => handleApproveOrganizer(u.uid)}
                            disabled={!hasVerification}
                            title={
                              !hasVerification
                                ? "Disabled: Organizer must send verification files before approval"
                                : "Approve Organizer"
                            }
                            className="p-2 bg-emerald-600 hover:bg-emerald-700 disabled:bg-zinc-800 disabled:text-zinc-600 disabled:border disabled:border-zinc-700 text-white rounded-lg transition inline-flex items-center gap-1 text-xs font-semibold"
                          >
                            <Check className="w-4 h-4" /> Approve
                          </button>
                        )}

                        <button
                          onClick={() => setDeleteModalUser(u)}
                          className="p-2 bg-red-500/10 hover:bg-red-500/20 text-red-400 rounded-lg transition inline-flex items-center"
                          title="Delete Account"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* USER DETAIL MODAL */}
      {selectedUserDetail && (
        <div className="fixed inset-0 bg-black/80 flex items-center justify-center p-4 z-50">
          <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-6 max-w-lg w-full space-y-6 max-h-[90vh] overflow-y-auto shadow-2xl">
            <div className="flex justify-between items-start border-b border-zinc-800 pb-4">
              <div>
                <h3 className="text-xl font-bold text-white">
                  {selectedUserDetail.fullName || "User Details"}
                </h3>
                <p className="text-xs text-zinc-400">UID: {selectedUserDetail.uid}</p>
              </div>
              <button
                onClick={() => setSelectedUserDetail(null)}
                className="text-zinc-400 hover:text-white p-1"
              >
                <X className="w-6 h-6" />
              </button>
            </div>

            <div className="space-y-4 text-sm">
              <div className="grid grid-cols-2 gap-4 bg-[#161616] p-4 rounded-xl">
                <div>
                  <span className="text-xs font-semibold text-zinc-500 block uppercase">Email</span>
                  <span className="text-zinc-200 font-medium">{selectedUserDetail.email || "N/A"}</span>
                </div>
                <div>
                  <span className="text-xs font-semibold text-zinc-500 block uppercase">Role</span>
                  <span className="text-zinc-200 font-medium">{selectedUserDetail.role || "Attendee"}</span>
                </div>
              </div>

              {/* Organizer Specs */}
              {selectedUserDetail.role === "Organizer" && (
                <div className="space-y-4 pt-2">
                  <h4 className="font-bold text-white text-sm border-b border-zinc-800 pb-2">
                    Organization Details & Verification
                  </h4>

                  <div className="grid grid-cols-2 gap-4 bg-[#161616] p-4 rounded-xl">
                    <div>
                      <span className="text-xs font-semibold text-zinc-500 block uppercase">Organization Name</span>
                      <span className="text-white font-medium">{selectedUserDetail.orgName || "Not set"}</span>
                    </div>
                    <div>
                      <span className="text-xs font-semibold text-zinc-500 block uppercase">Organization Phone</span>
                      <span className="text-white font-medium">{selectedUserDetail.orgPhone || "Not set"}</span>
                    </div>
                  </div>

                  <div>
                    <span className="text-xs font-semibold text-zinc-500 block uppercase mb-1">
                      Submitted Notes / Details
                    </span>
                    <p className="bg-[#161616] p-3 rounded-xl text-xs text-zinc-300">
                      {selectedUserDetail.approvalNotes || "No details provided by organizer."}
                    </p>
                  </div>

                  {/* Document Preview */}
                  <div>
                    <span className="text-xs font-semibold text-zinc-500 block uppercase mb-2">
                      Verification Document
                    </span>
                    {selectedUserDetail.approvalDocumentUrl ? (
                      <a
                        href={selectedUserDetail.approvalDocumentUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="block relative group rounded-xl overflow-hidden border border-zinc-700"
                      >
                        <img
                          src={selectedUserDetail.approvalDocumentUrl}
                          alt="Verification Document"
                          className="w-full max-h-56 object-cover rounded-xl"
                        />
                        <div className="absolute inset-0 bg-black/60 opacity-0 group-hover:opacity-100 transition flex items-center justify-center text-white text-xs font-semibold gap-2">
                          <ExternalLink className="w-4 h-4" /> Open Full Resolution Document
                        </div>
                      </a>
                    ) : (
                      <div className="p-4 bg-amber-500/10 border border-amber-500/20 text-amber-400 rounded-xl text-xs flex items-center gap-2">
                        <AlertCircle className="w-4 h-4 flex-shrink-0" />
                        Organizer has NOT uploaded any verification document file yet.
                      </div>
                    )}
                  </div>

                  {/* Actions inside Detail Modal */}
                  {selectedUserDetail.isApproved !== true && (
                    <div className="pt-2">
                      {!selectedUserDetail.approvalDocumentUrl &&
                      (!selectedUserDetail.approvalNotes || selectedUserDetail.approvalNotes.trim().length === 0) ? (
                        <p className="text-xs text-amber-400 bg-amber-500/10 p-3 rounded-xl border border-amber-500/20 mb-3">
                          ⚠️ "Approve Organizer" button is disabled because the organizer has not submitted any verification documents or notes.
                        </p>
                      ) : null}

                      <div className="flex gap-3">
                        <button
                          onClick={() => handleApproveOrganizer(selectedUserDetail.uid)}
                          disabled={
                            !selectedUserDetail.approvalDocumentUrl &&
                            (!selectedUserDetail.approvalNotes || selectedUserDetail.approvalNotes.trim().length === 0)
                          }
                          className="flex-1 py-2.5 bg-emerald-600 hover:bg-emerald-700 disabled:bg-zinc-800 disabled:text-zinc-600 text-white text-sm font-semibold rounded-xl transition flex items-center justify-center gap-2"
                        >
                          <Check className="w-4 h-4" /> Approve Organizer
                        </button>
                        <button
                          onClick={() => handleRejectOrganizer(selectedUserDetail.uid)}
                          className="flex-1 py-2.5 bg-red-600/20 hover:bg-red-600/30 text-red-400 border border-red-500/30 text-sm font-semibold rounded-xl transition flex items-center justify-center gap-2"
                        >
                          <X className="w-4 h-4" /> Reject Request
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* DELETE CONFIRMATION MODAL */}
      {deleteModalUser && (
        <div className="fixed inset-0 bg-black/80 flex items-center justify-center p-4 z-50">
          <div className="bg-[#1E1E1E] border border-zinc-800 rounded-2xl p-6 max-w-sm w-full space-y-4">
            <h3 className="text-lg font-bold text-white">Delete User Account</h3>
            <p className="text-sm text-zinc-400">
              Are you sure you want to delete the user record for{" "}
              <span className="text-white font-semibold">{deleteModalUser.fullName || deleteModalUser.email}</span>?
            </p>
            <div className="flex gap-3 pt-2">
              <button
                onClick={handleDeleteUser}
                className="flex-1 py-2.5 bg-red-600 hover:bg-red-700 text-white text-sm font-semibold rounded-xl transition"
              >
                Permanently Delete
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
