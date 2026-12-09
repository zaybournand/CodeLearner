"use client";

import { RequireAuth } from "@/components/RequireAuth";
import React, { useState, useEffect, useRef } from "react";
import { useParams, useRouter } from "next/navigation";
import { Send, Users, Loader2, UserCircle, ArrowLeft } from "lucide-react";
import { readPending, savePending, submitPending, type PendingRequest } from "@/lib/reliable-requests";
import { api, errorMessage } from "@/lib/api";
import SockJS from "sockjs-client";
import { Client } from "@stomp/stompjs";

import { API_URL } from "@/app/utils/api";
import { useAuth } from "@/app/Auth";

interface ChatMessage {
  id?: number;
  message: string;
  sender: string;
  topic: string;
  timestamp?: string;
}


function ChatContent() {
  const params = useParams();
  const langId = (params.langId as string).toLowerCase();
  const router = useRouter();

  const { user } = useAuth();
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [inputText, setInputText] = useState("");
  const [loading, setLoading] = useState(true);
  const [connected, setConnected] = useState(false);
  const [error, setError] = useState("");
  const [pending, setPending] = useState<PendingRequest<{message: string; topic: string}> | null>(null);
  const [sending, setSending] = useState(false);
  const sendingRef = useRef(false);
  const storageKey = `pending-chat:${user!.id}:${langId}`;
  useEffect(() => {
    try { setPending(readPending(storageKey)); }
    catch { setError("Unable to read your pending message. Please check browser storage before sending again."); }
  }, [storageKey]);

  const stompClientRef = useRef<Client | null>(null);
  const messagesEndRef = useRef<HTMLDivElement>(null);

  const handleGoBack = () => {
    router.push("/");
  }

  useEffect(() => {
    const controller = new AbortController();
    let active = true;
    api.get<ChatMessage[]>(`/api/v1/chat/${langId}`, { signal: controller.signal })
      .then(({ data }) => {
        setMessages(previous => [...data, ...previous.filter(message => message.topic === langId && !data.some(saved => saved.id === message.id))]);
      })
      .catch(error => { if (active) setError(errorMessage(error, "Unable to load chat history.")); })
      .finally(() => { if (active) setLoading(false); });

    const client = new Client({
      webSocketFactory: () => new SockJS(`${API_URL}/ws`),
      reconnectDelay: 5000,

      onConnect: () => {
        if (!active) return;
        setConnected(true);

        const receipt = crypto.randomUUID();
        client.watchForReceipt(receipt, () => {
          void api.get<ChatMessage[]>(`/api/v1/chat/${langId}`).then(({data}) => {
            if (active) setMessages(previous => [...data, ...previous.filter(message => !data.some(saved => saved.id === message.id))]);
          }).catch(() => { if (active) setError("Unable to refresh chat history. Reload to try again."); });
        });
        client.subscribe(`/topic/messages.${langId}`, (msg) => {
          if (!active) return;
          try {
            const incomingMessage: ChatMessage = JSON.parse(msg.body);
            setMessages(prev => prev.some(message => message.id === incomingMessage.id) ? prev : [...prev, incomingMessage]);
          } catch { setError("An unreadable message was received."); }
        }, { receipt });
      },

      onWebSocketClose: () => { if (active) setConnected(false); },
      onStompError: () => { if (active) { setConnected(false); setError("Chat is unavailable. Reconnecting…"); } },
    });

    client.activate();
    stompClientRef.current = client;

    return () => {
      active = false;
      controller.abort();
      void client.deactivate();
      stompClientRef.current = null;
    };
  }, [langId]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages]);

  const send = async () => {
    if (!user || sendingRef.current || (!pending && !inputText.trim())) return;
    sendingRef.current = true;
    setSending(true);
    try {
      const request = pending || savePending(storageKey, "/api/v1/chat", "post", { message: inputText, topic: langId });
      setPending(request);
      setError("");
      const saved = await submitPending<ChatMessage>(storageKey, request);
      setMessages(previous => previous.some(message => message.id === saved.id) ? previous : [...previous, saved]);
      setPending(null);
      setInputText("");
    } catch (error) {
      setError(errorMessage(error, "Delivery is not confirmed. Retry the pending message safely."));
    } finally { sendingRef.current = false; setSending(false); }
  };
  const handleSend = (event: React.FormEvent) => { event.preventDefault(); void send(); };

  return (
    <div className="max-w-6xl mx-auto h-[calc(100vh-64px)] flex flex-col p-4 font-sans text-slate-800">

      {/* Header */}
      <div className="bg-white border border-slate-200 rounded-t-2xl p-4 flex justify-between items-center shadow-sm">
        <div className="flex items-center gap-4">
            <button
              onClick={handleGoBack}
              className="p-2 hover:bg-slate-100 rounded-lg text-slate-500 hover:text-blue-600 transition-colors"
              title="Return Home"
            >
              <ArrowLeft size={20} />
            </button>

            <div>
                <h2 className="text-xl font-bold capitalize flex items-center gap-2">
                    {langId} Community
                </h2>
                <p className="text-xs text-slate-400">Topic: {langId}</p>
            </div>
        </div>

        <div className="flex items-center gap-2 text-emerald-600 bg-emerald-50 px-3 py-1 rounded-full text-sm font-bold border border-emerald-100">
          <Users size={16} /> {connected ? "Live" : "Connecting…"}
        </div>
      </div>

      {error && <p role="alert" className="p-3 text-red-700">{error}</p>}
      {/* Messages Area */}
      <div className="flex-1 bg-slate-50/50 border-x border-slate-200 p-6 overflow-y-auto space-y-4">
        {loading && (
            <div className="flex justify-center py-10">
                <Loader2 className="animate-spin text-blue-600" />
            </div>
        )}

        {!loading && messages.length === 0 && (
            <div className="text-center py-10 text-slate-400">
                <p>No messages yet. Be the first to say hello!</p>
            </div>
        )}

        {messages.map((msg, index) => {
          const senderName = user?.username || user?.email;
          const isMe = msg.sender === senderName;

          return (
            <div key={msg.id || index} className={`flex ${isMe ? 'justify-end' : 'justify-start'}`}>
                <div className={`max-w-[80%] ${isMe ? 'items-end' : 'items-start'} flex flex-col`}>
                    <div className="flex items-center gap-2 mb-1">
                        {!isMe && <UserCircle size={14} className="text-slate-400" />}
                        <span className="text-xs font-bold text-slate-500">
                            {msg.sender}
                        </span>
                    </div>
                    <div className={`p-4 rounded-2xl shadow-sm text-sm leading-relaxed ${
                        isMe
                        ? 'bg-blue-600 text-white rounded-tr-none'
                        : 'bg-white text-slate-700 border border-slate-200 rounded-tl-none'
                    }`}>
                        {msg.message}
                    </div>
                </div>
            </div>
          );
        })}
        <div ref={messagesEndRef} />
      </div>

      {pending && <div role="status" className="border p-4 bg-yellow-50">
        <p>{pending.payload.message}</p>
        <p>{sending ? "Saving…" : "Not confirmed yet. Your message is saved on this device for retry."}</p>
        <button type="button" disabled={sending} className="underline" onClick={() => void send()}>Retry same message</button>
      </div>}
      {/* Input Area */}
      <div className="bg-white border border-slate-200 rounded-b-2xl p-4 shadow-sm">
        <form onSubmit={handleSend} className="flex gap-2">
          <input
            type="text"
            aria-label="Chat message"
            maxLength={255}
            value={inputText}
            onChange={(e) => setInputText(e.target.value)}
            placeholder={user ? `Message the ${langId} community...` : "Please log in to chat"}
            disabled={!user || !!pending || sending}
            className="flex-1 bg-slate-100 border-transparent focus:bg-white focus:border-blue-500 rounded-xl px-4 py-3 outline-none focus:ring-4 focus:ring-blue-500/10 transition-all disabled:opacity-50"
          />
          <button
            type="submit"
            aria-label="Send message"
            disabled={!user || sending || !!pending || !inputText.trim()}
            className="bg-blue-600 text-white p-3 rounded-xl hover:bg-blue-700 transition-colors shadow-lg shadow-blue-200 disabled:opacity-50 disabled:shadow-none active:scale-95"
          >
            <Send size={20} />
          </button>
        </form>
      </div>
    </div>
  );
}
export default function ChatPage() { const params = useParams(); return <RequireAuth><ChatContent key={String(params.langId)} /></RequireAuth>; }
