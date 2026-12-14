"use client";

import React, { useEffect, useState } from "react";
import { collection, query, where, onSnapshot, doc, updateDoc } from "firebase/firestore";
import { db } from "@/lib/firebase";
import { useAuth } from "@/context/AuthContext";
import { useRouter } from "next/navigation";
import { Check, X, Calendar, MapPin, Tag, AlertCircle } from "lucide-react";
import { PageHeader, Card, Button } from "@/components/ui/UIComponents";

interface EventItem {
  id: string;
  title?: string;
  description?: string;
  location?: string;
  date?: string;
  imageUrl?: string;
  price?: string;
  organizerId?: string;
  status?: string;
}

export default function ApprovalsPage() {
  const { user, isAdmin, loading } = useAuth();
  const router = useRouter();
  const [pendingEvents, setPendingEvents] = useState<EventItem[]>([]);
  const [actionLoading, setActionLoading] = useState<string | null>(null);

  useEffect(() => {
    if (!loading && (!user || !isAdmin)) {
      router.push("/login");
    }
  }, [user, isAdmin, loading, router]);

  useEffect(() => {
    if (!user || !isAdmin) return;

    const q = query(collection(db, "events"), where("status", "==", "pending"));
    const unsub = onSnapshot(q, (snapshot) => {
      const eventsList: EventItem[] = [];
      snapshot.forEach((docSnap) => {
        eventsList.push({ id: docSnap.id, ...docSnap.data() });
      });
      setPendingEvents(eventsList);
    });

    return () => unsub();
  }, [user, isAdmin]);

  const handleApprove = async (eventId: string) => {
    setActionLoading(eventId);
    try {
      await updateDoc(doc(db, "events", eventId), {
        status: "approved",
      });
    } catch (err) {
      console.error("Error approving event:", err);
      alert("Failed to approve event.");
    } finally {
      setActionLoading(null);
    }
  };

  const handleReject = async (eventId: string) => {
    setActionLoading(eventId);
    try {
      await updateDoc(doc(db, "events", eventId), {
        status: "rejected",
      });
    } catch (err) {
      console.error("Error rejecting event:", err);
      alert("Failed to reject event.");
    } finally {
      setActionLoading(null);
    }
  };

  if (loading) return <div className="text-[#A9B1C2]">Loading requests...</div>;

  return (
    <div className="space-y-8">
      <PageHeader
        title="Event Approvals"
        subtitle="Review pending event submissions from organizers"
      />

      {pendingEvents.length === 0 ? (
        <Card className="p-12 text-center">
          <AlertCircle className="w-12 h-12 text-[#A9B1C2] mx-auto mb-4" />
          <h3 className="text-lg font-bold text-[#F2F0EB]">No Pending Event Requests</h3>
          <p className="text-sm text-[#A9B1C2] mt-1">All event submissions have been reviewed.</p>
        </Card>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {pendingEvents.map((event) => (
            <Card
              key={event.id}
              className="p-0 overflow-hidden flex flex-col justify-between"
            >
              <div>
                {/* Event Image */}
                {event.imageUrl ? (
                  <img
                    src={event.imageUrl}
                    alt={event.title || "Event Image"}
                    className="w-full h-48 object-cover"
                  />
                ) : (
                  <div className="w-full h-48 bg-[#121826] flex items-center justify-center text-[#A9B1C2] text-sm">
                    No Image Provided
                  </div>
                )}

                <div className="p-6 space-y-4">
                  <h2 className="text-xl font-bold text-[#F2F0EB] line-clamp-1">
                    {event.title || "Untitled Event"}
                  </h2>

                  <div className="space-y-2 text-sm text-[#A9B1C2]">
                    <div className="flex items-center gap-2">
                      <Calendar className="w-4 h-4 text-[#FF9A52]" />
                      <span>{event.date || "No date set"}</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <MapPin className="w-4 h-4 text-[#FF9A52]" />
                      <span className="line-clamp-1">{event.location || "No location set"}</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <Tag className="w-4 h-4 text-[#FF9A52]" />
                      <span>Price: {event.price ? `${event.price} ETB` : "Free"}</span>
                    </div>
                  </div>

                  {event.description && (
                    <p className="text-xs text-[#A9B1C2] line-clamp-3 bg-[#121826] p-3 rounded-xl border border-[#8B95AB]/20">
                      {event.description}
                    </p>
                  )}
                </div>
              </div>

              {/* Action Buttons */}
              <div className="p-6 pt-0 grid grid-cols-2 gap-3">
                <Button
                  onClick={() => handleApprove(event.id)}
                  disabled={actionLoading === event.id}
                  className="bg-emerald-600 hover:bg-emerald-700 text-white"
                >
                  <Check className="w-4 h-4" />
                  Approve
                </Button>
                <Button
                  onClick={() => handleReject(event.id)}
                  disabled={actionLoading === event.id}
                  variant="danger"
                >
                  <X className="w-4 h-4" />
                  Reject
                </Button>
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
