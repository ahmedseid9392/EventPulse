"use client";

import React, { useEffect, useState } from "react";
import { collection, onSnapshot, doc, updateDoc, setDoc } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Check, X, Eye, AlertCircle, ExternalLink, Power, UserCheck, UserX } from "lucide-react";
import { PageHeader, Card, Button, Input, Select, Badge, Modal } from "@/components/ui/UIComponents";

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
  isActive?: boolean;
}

export default function UsersPage() {
  const { user: currentUser, isAdmin, loading } = useAuth();
  const router = useRouter();

  const [users, setUsers] = useState<UserRecord[]>([]);
  const [searchTerm, setSearchTerm] = useState("");
  const [roleFilter, setRoleFilter] = useState<string>("ALL");
  const [statusFilter, setStatusFilter] = useState<string>("ALL");

  const [selectedUserDetail, setSelectedUserDetail] = useState<UserRecord | null>(null);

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

      // Send approval notification to Organizer
      const notifRef = doc(collection(db, "users", uid, "notifications"));
      await setDoc(notifRef, {
        id: notifRef.id,
        title: "Organizer Account Verified ✅",
        message: "Your organizer account is active. You can now publish and manage events.",
        type: "APPROVAL",
        timestamp: Date.now(),
        isRead: false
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

  const handleToggleUserActive = async (targetUser: UserRecord) => {
    const nextActive = targetUser.isActive === false ? true : false;
    try {
      await updateDoc(doc(db, "users", targetUser.uid), {
        isActive: nextActive,
        updatedAt: Date.now(),
      });
      if (selectedUserDetail?.uid === targetUser.uid) {
        setSelectedUserDetail((prev) => (prev ? { ...prev, isActive: nextActive } : null));
      }
    } catch (err) {
      console.error(err);
      alert("Failed to change user activation status.");
    }
  };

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
      (statusFilter === "REJECTED" && u.role === "Organizer" && u.approvalStatus === "rejected") ||
      (statusFilter === "DEACTIVATED" && u.isActive === false);

    return matchesSearch && matchesRole && matchesStatus;
  });

  if (loading) return <div className="text-[#94A3B8]">Loading user database...</div>;

  return (
    <div className="space-y-8 max-w-7xl mx-auto">
      <PageHeader
        title="User & Organizer Management"
        subtitle="Search, filter, view details, approve credentials, and activate or deactivate user accounts"
      />

      {/* Search and Filters Bar */}
      <Card className="p-4 flex flex-col md:flex-row gap-4 justify-between items-center">
        <div className="relative w-full md:w-96">
          <Input
            placeholder="Search by name, email, or org..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
          />
        </div>

        <div className="flex flex-wrap items-center gap-4 w-full md:w-auto">
          <Select
            label="Role"
            value={roleFilter}
            onChange={(e) => setRoleFilter(e.target.value)}
            options={[
              { label: "All Roles", value: "ALL" },
              { label: "Attendees", value: "ATTENDEE" },
              { label: "Organizers", value: "ORGANIZER" },
              { label: "Admins", value: "ADMIN" }
            ]}
          />

          <Select
            label="Status"
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            options={[
              { label: "All Statuses", value: "ALL" },
              { label: "Pending Organizers", value: "PENDING" },
              { label: "Approved Organizers", value: "APPROVED" },
              { label: "Rejected Organizers", value: "REJECTED" },
              { label: "Deactivated Users", value: "DEACTIVATED" }
            ]}
          />
        </div>
      </Card>

      {/* Users Data Table */}
      <Card className="p-0 overflow-hidden">
        <div className="overflow-x-auto w-full">
          <table className="w-full text-left text-sm text-[#F8FAFC]">
            <thead className="bg-[#0F172A] text-xs uppercase font-semibold text-[#94A3B8] border-b border-[#64748B]/20">
              <tr>
                <th className="px-6 py-4">User Details</th>
                <th className="px-6 py-4">Role</th>
                <th className="px-6 py-4">Verification</th>
                <th className="px-6 py-4">Account Status</th>
                <th className="px-6 py-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#64748B]/15">
              {filteredUsers.length === 0 ? (
                <tr>
                  <td colSpan={5} className="px-6 py-12 text-center text-[#94A3B8]">
                    No users match your criteria.
                  </td>
                </tr>
              ) : (
                filteredUsers.map((u) => {
                  const isOrganizerRole = u.role === "Organizer";
                  const isPending = isOrganizerRole && u.isApproved !== true;
                  const isDeactivated = u.isActive === false;
                  const hasVerification = Boolean(
                    u.approvalDocumentUrl || (u.approvalNotes && u.approvalNotes.trim().length > 0)
                  );

                  return (
                    <tr key={u.uid} className="hover:bg-white/5 transition">
                      <td className="px-6 py-4">
                        <div className="font-semibold text-[#F8FAFC]">{u.fullName || "Unnamed User"}</div>
                        <div className="text-xs text-[#94A3B8]">{u.email || "No email"}</div>
                      </td>

                      <td className="px-6 py-4">
                        <span
                          className={`inline-block px-2.5 py-1 rounded-lg text-xs font-semibold uppercase ${
                            u.role === "admin"
                              ? "bg-red-500/15 text-red-400 border border-red-500/20"
                              : isOrganizerRole
                              ? "bg-[#FB923C]/15 text-[#FB923C] border border-[#FB923C]/20"
                              : "bg-blue-500/15 text-blue-400 border border-blue-500/20"
                          }`}
                        >
                          {u.role || "Attendee"}
                        </span>
                      </td>

                      <td className="px-6 py-4">
                        {isOrganizerRole ? (
                          hasVerification ? (
                            <span className="text-xs text-emerald-400 font-semibold bg-emerald-500/10 px-2.5 py-1 rounded-lg border border-emerald-500/20">
                              Files Attached
                            </span>
                          ) : (
                            <span className="text-xs text-amber-400 font-semibold bg-amber-500/10 px-2.5 py-1 rounded-lg border border-amber-500/20">
                              No Files Sent
                            </span>
                          )
                        ) : (
                          <span className="text-xs text-[#94A3B8]">N/A</span>
                        )}
                      </td>

                      <td className="px-6 py-4">
                        {isDeactivated ? (
                          <Badge variant="danger">Deactivated</Badge>
                        ) : isOrganizerRole ? (
                          <Badge status={u.isApproved ? "approved" : u.approvalStatus === "rejected" ? "rejected" : "pending"} />
                        ) : (
                          <Badge status="active" />
                        )}
                      </td>

                      <td className="px-6 py-4 text-right">
                        <div className="flex items-center justify-end gap-2 flex-wrap">
                          <Button
                            onClick={() => setSelectedUserDetail(u)}
                            variant="secondary"
                            className="py-1.5 px-3 text-xs min-h-[36px]"
                          >
                            <Eye className="w-3.5 h-3.5 text-[#FB923C]" /> Details
                          </Button>

                          {isPending && (
                            <Button
                              onClick={() => handleApproveOrganizer(u.uid)}
                              disabled={!hasVerification}
                              className="py-1.5 px-3 text-xs min-h-[36px] bg-emerald-600 hover:bg-emerald-700 text-white"
                            >
                              <Check className="w-3.5 h-3.5" /> Approve
                            </Button>
                          )}

                          <Button
                            onClick={() => handleToggleUserActive(u)}
                            variant={isDeactivated ? "secondary" : "danger"}
                            className={`py-1.5 px-3 text-xs min-h-[36px] ${
                              isDeactivated ? "bg-emerald-600/20 text-emerald-400 hover:bg-emerald-600/30 border-emerald-500/30" : ""
                            }`}
                            title={isDeactivated ? "Activate User Account" : "Deactivate User Account"}
                          >
                            {isDeactivated ? (
                              <>
                                <UserCheck className="w-3.5 h-3.5 mr-1" /> Activate
                              </>
                            ) : (
                              <>
                                <UserX className="w-3.5 h-3.5 mr-1" /> Deactivate
                              </>
                            )}
                          </Button>
                        </div>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </Card>

      {/* USER DETAIL MODAL */}
      <Modal
        isOpen={selectedUserDetail !== null}
        onClose={() => setSelectedUserDetail(null)}
        title={selectedUserDetail?.fullName || "User Details"}
      >
        {selectedUserDetail && (
          <div className="space-y-4 text-sm">
            <div className="grid grid-cols-2 gap-4 bg-[#0F172A] p-4 rounded-xl border border-[#64748B]/20">
              <div>
                <span className="text-xs font-semibold text-[#94A3B8] block uppercase">Email</span>
                <span className="text-[#F8FAFC] font-medium">{selectedUserDetail.email || "N/A"}</span>
              </div>
              <div>
                <span className="text-xs font-semibold text-[#94A3B8] block uppercase">Role & Status</span>
                <span className="text-[#F8FAFC] font-medium">
                  {selectedUserDetail.role || "Attendee"} ({selectedUserDetail.isActive === false ? "Deactivated" : "Active"})
                </span>
              </div>
            </div>

            {selectedUserDetail.role === "Organizer" && (
              <div className="space-y-4 pt-2">
                <h4 className="font-bold text-[#F8FAFC] text-sm border-b border-[#64748B]/20 pb-2">
                  Organization Details & Verification
                </h4>

                <div className="grid grid-cols-2 gap-4 bg-[#0F172A] p-4 rounded-xl border border-[#64748B]/20">
                  <div>
                    <span className="text-xs font-semibold text-[#94A3B8] block uppercase">Organization Name</span>
                    <span className="text-[#F8FAFC] font-medium">{selectedUserDetail.orgName || "Not set"}</span>
                  </div>
                  <div>
                    <span className="text-xs font-semibold text-[#94A3B8] block uppercase">Organization Phone</span>
                    <span className="text-[#F8FAFC] font-medium">{selectedUserDetail.orgPhone || "Not set"}</span>
                  </div>
                </div>

                <div>
                  <span className="text-xs font-semibold text-[#94A3B8] block uppercase mb-1">
                    Submitted Notes / Details
                  </span>
                  <p className="bg-[#0F172A] p-3 rounded-xl text-xs text-[#F8FAFC] border border-[#64748B]/20">
                    {selectedUserDetail.approvalNotes || "No details provided by organizer."}
                  </p>
                </div>

                <div>
                  <span className="text-xs font-semibold text-[#A9B1C2] block uppercase mb-2">
                    Verification Document
                  </span>
                  {selectedUserDetail.approvalDocumentUrl ? (
                    <a
                      href={selectedUserDetail.approvalDocumentUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="block relative group rounded-xl overflow-hidden border border-[#8B95AB]/30"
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
                      <AlertCircle className="w-4 h-4 shrink-0" />
                      Organizer has NOT uploaded any verification document file yet.
                    </div>
                  )}
                </div>

                {selectedUserDetail.isApproved !== true && (
                  <div className="flex flex-col-reverse sm:flex-row gap-3 pt-2">
                    <Button
                      onClick={() => handleRejectOrganizer(selectedUserDetail.uid)}
                      variant="danger"
                      className="w-full sm:flex-1"
                    >
                      <X className="w-4 h-4" /> Reject
                    </Button>
                    <Button
                      onClick={() => handleApproveOrganizer(selectedUserDetail.uid)}
                      disabled={
                        !selectedUserDetail.approvalDocumentUrl &&
                        (!selectedUserDetail.approvalNotes || selectedUserDetail.approvalNotes.trim().length === 0)
                      }
                      className="w-full sm:flex-1 bg-emerald-600 hover:bg-emerald-700 text-white"
                    >
                      <Check className="w-4 h-4" /> Approve
                    </Button>
                  </div>
                )}
              </div>
            )}
          </div>
        )}
      </Modal>
    </div>
  );
}
