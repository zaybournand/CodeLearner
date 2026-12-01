"use client";
import { useEffect, useState } from "react";
import Link from "next/link";
import { RequireAuth } from "@/components/RequireAuth";
import { Button } from "@/components/Button";
import { Input } from "@/components/Input";
import { api, errorMessage } from "@/lib/api";
import type { RoadmapStep } from "@/lib/types";
const subjects = ['react', 'javascript', 'typescript', 'html-css', 'java', 'spring-boot', 'python', 'go', 'rust', 'sql', 'cpp', 'swift', 'c-sharp', 'ruby'];
type Draft = { id?: number; title: string; description: string };
function AdminEditor() {
 const [topic,setTopic] = useState('react');
 const [steps,setSteps] = useState<RoadmapStep[]>([]);
 const [draft,setDraft] = useState<Draft | null>(null);
 const [loading,setLoading] = useState(true);
 const [busy,setBusy] = useState(false);
 const [error,setError] = useState('');
 const [notice,setNotice] = useState('');
 const [revision,setRevision] = useState(0);
 useEffect(() => {
  const controller = new AbortController();
  api.get<RoadmapStep[]>(`/api/v1/roadmaps/${topic}`, { signal: controller.signal })
   .then(({data}) => { setSteps(data); setError(''); })
   .catch(error => { if (!controller.signal.aborted) setError(errorMessage(error,'Could not load roadmap.')); })
   .finally(() => { if (!controller.signal.aborted) setLoading(false); });
  return () => controller.abort();
 },[topic,revision]);
 async function save(event: React.FormEvent) {
  event.preventDefault(); if (!draft) return;
  setBusy(true); setError(''); setNotice('');
  try {
   const payload = { topic, title:draft.title, description:draft.description, stepOrder:draft.id ? steps.findIndex(step => step.id === draft.id)+1 : steps.length+1 };
   if (draft.id) await api.put(`/api/v1/roadmaps/${draft.id}`,payload);
   else await api.post('/api/v1/roadmaps',payload);
   setDraft(null); setNotice('Step saved.'); setLoading(true); setRevision(value => value+1);
  } catch(error) { setError(errorMessage(error,'Could not save step.')); }
  finally { setBusy(false); }
 }
 async function remove(id:number) {
  if (!window.confirm('Delete this step and its saved progress?')) return;
  setBusy(true); setError(''); setNotice('');
  try { await api.delete(`/api/v1/roadmaps/${id}`); setDraft(null); setNotice('Step deleted.'); setLoading(true); setRevision(value => value+1); }
  catch(error) { setError(errorMessage(error,'Could not delete step.')); }
  finally { setBusy(false); }
 }
 return <main className="max-w-4xl mx-auto p-6 md:p-12">
  <Link href="/" className="underline">Back to subjects</Link>
  <h1 className="text-3xl font-bold my-6">Manage roadmaps</h1>
  <label className="block mb-6">Subject<select className="block border rounded-lg p-3 mt-2 w-full" value={topic} disabled={busy} onChange={event => { setTopic(event.target.value); setDraft(null); setSteps([]); setLoading(true); setError(''); setNotice(''); }}>{subjects.map(subject => <option key={subject} value={subject}>{subject}</option>)}</select></label>
  {error && <p role="alert" className="text-red-700 mb-4">{error} <button className="underline" onClick={() => {setLoading(true);setRevision(value=>value+1);}}>Retry loading</button></p>}
  {notice && <p role="status" className="text-green-700 mb-4">{notice}</p>}
  {loading ? <p role="status">Loading roadmap…</p> : <>
   <Button disabled={busy || !!draft || !!error} onClick={() => setDraft({title:'',description:''})}>Add step</Button>
   {!steps.length && !error && <p className="my-6">No steps yet.</p>}
   <ol className="space-y-3 my-6">{steps.map((step,index) => <li key={step.id} className="bg-white border rounded-xl p-4 flex items-center gap-4"><span>{index+1}.</span><div className="flex-1"><h2 className="font-bold">{step.title}</h2><p>{step.description}</p></div><button disabled={busy} className="underline" onClick={() => setDraft(step)}>Edit</button><button disabled={busy} className="text-red-700 underline" onClick={() => void remove(step.id)}>Delete</button></li>)}</ol>
  </>}
  {draft && <form onSubmit={save} className="bg-white border rounded-xl p-6 space-y-4"><h2 className="text-xl">{draft.id ? 'Edit step' : 'New step'}</h2><label className="block">Title<Input required maxLength={255} value={draft.title} onChange={event => setDraft({...draft,title:event.target.value})} disabled={busy} /></label><label className="block">Description<textarea maxLength={255} className="border rounded-lg p-3 w-full" value={draft.description} onChange={event => setDraft({...draft,description:event.target.value})} disabled={busy} /></label><Button disabled={busy}>{busy ? 'Saving…' : 'Save step'}</Button><button type="button" disabled={busy} className="underline" onClick={() => setDraft(null)}>Cancel</button></form>}
 </main>;
}
export default function AdminPage() { return <RequireAuth admin><AdminEditor /></RequireAuth>; }
