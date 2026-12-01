"use client";

import { useState } from 'react';
import Link from 'next/link';
import { useAuth } from './Auth';
import { Code2, Terminal, Layout, Database, Smartphone, BookOpen, ArrowUpRight, ArrowRight, Search, MessageCircle, LogOut } from 'lucide-react';

const LANGUAGES = [
  { id: 'react', name: 'React', category: 'Frontend', icon: <Code2 />, color: 'text-sky-500', bg: 'bg-sky-50', desc: 'Build interfaces with reusable components.' },
  { id: 'javascript', name: 'JavaScript', category: 'Frontend', icon: <Code2 />, color: 'text-yellow-500', bg: 'bg-yellow-50', desc: 'Learn the language of the web.' },
  { id: 'typescript', name: 'TypeScript', category: 'Frontend', icon: <Code2 />, color: 'text-blue-600', bg: 'bg-blue-50', desc: 'Add types to JavaScript.' },
  { id: 'html-css', name: 'HTML/CSS', category: 'Frontend', icon: <Layout />, color: 'text-orange-600', bg: 'bg-orange-50', desc: 'Structure and style web pages.' },
  { id: 'java', name: 'Java', category: 'Backend', icon: <Terminal />, color: 'text-red-500', bg: 'bg-red-50', desc: 'Build object-oriented applications.' },
  { id: 'spring-boot', name: 'Spring Boot', category: 'Backend', icon: <Terminal />, color: 'text-emerald-500', bg: 'bg-emerald-50', desc: 'Create Java services and APIs.' },
  { id: 'python', name: 'Python', category: 'Backend', icon: <Terminal />, color: 'text-blue-500', bg: 'bg-blue-50', desc: 'Write scripts, work with data, and build apps.' },
  { id: 'go', name: 'Go', category: 'Backend', icon: <Terminal />, color: 'text-cyan-500', bg: 'bg-cyan-50', desc: 'Build fast, concurrent services.' },
  { id: 'rust', name: 'Rust', category: 'Backend', icon: <Terminal />, color: 'text-orange-700', bg: 'bg-orange-50', desc: 'Write fast, memory-safe software.' },
  { id: 'sql', name: 'SQL', category: 'Database', icon: <Database />, color: 'text-blue-600', bg: 'bg-blue-100', desc: 'Query and organize your data.' },
  { id: 'cpp', name: 'C++', category: 'Systems', icon: <Terminal />, color: 'text-blue-700', bg: 'bg-blue-50', desc: 'Build games and high-performance software.' },
  { id: 'swift', name: 'Swift', category: 'Mobile', icon: <Smartphone />, color: 'text-orange-500', bg: 'bg-orange-50', desc: 'Create apps for Apple platforms.' },
  { id: 'c-sharp', name: 'C#', category: 'Backend', icon: <Terminal />, color: 'text-purple-600', bg: 'bg-purple-50', desc: 'Build web apps, desktop apps, and games.' },
  { id: 'ruby', name: 'Ruby', category: 'Backend', icon: <Code2 />, color: 'text-red-700', bg: 'bg-red-50', desc: 'Write expressive, readable applications.' }
];



const CATEGORIES = ['All', 'Frontend', 'Backend', 'Database', 'Mobile', 'Systems'];

export default function HomePage() {
  const [filter, setFilter] = useState('All');
  const [query, setQuery] = useState('');
  const { user, logout } = useAuth();
  const filteredLanguages = LANGUAGES.filter(language =>
    (filter === 'All' || language.category === filter) &&
    `${language.name} ${language.category} ${language.desc}`.toLowerCase().includes(query.toLowerCase())
  );

  return (
    <div className="notebook-home">
      <a className="skip-link" href="#subjects">Skip to learning paths</a>
      <header className="site-header">
        <Link href="/" className="wordmark"><span className="brand-icon"><BookOpen size={22} /></span>codelearner<span className="brand-dot">.</span></Link>
        <nav aria-label="Main navigation" className="header-nav">
          <a href="#subjects" className="nav-current">Explore paths</a>
          <Link href="/dashboard">My learning</Link>
          {user?.role === "ADMIN" && <Link href="/admin">Admin</Link>}
        </nav>
        <div className="account-nav">
          {user ? <><span className="account-name">{user.username || user.email}</span><button className="icon-button" onClick={logout} aria-label="Sign out"><LogOut size={19} /></button></> : <><Link href="/login" className="sign-in">Log in</Link><Link href="/signup" className="ink-button small">Start learning <ArrowUpRight size={16} /></Link></>}
        </div>
      </header>

      <main className="notebook-main">
        <section className="notebook-hero" aria-labelledby="hero-title">
          <div className="hero-copy">
            <h1 id="hero-title">Learn code.<br /><span className="underlined">Make it yours.</span></h1>
            <p>Clear learning paths, useful resources, and a place to ask questions.</p>
            <div className="hero-actions"><a className="ink-button" href="#subjects">Explore subjects <ArrowRight size={18} /></a></div>
          </div>
          <div className="hero-art" aria-hidden="true">
            <div className="lesson-paper">
              <div className="paper-holes"><i /><i /><i /><i /><i /></div>
              <div className="lesson-top"><span>JAVASCRIPT</span><span>01</span></div>
              <h2>Hello, world.</h2>
              <div className="code-scrap"><div><span className="code-purple">const</span> message = <span className="code-orange">"Hello, world!"</span>;</div><div>&nbsp;</div><div>console.<span className="code-green">log</span>(message);</div></div>
            </div>
          </div>
        </section>

        <section id="subjects" className="subjects-section" aria-labelledby="subjects-title">
          <div className="section-heading"><h2 id="subjects-title">Subjects</h2><label className="subject-search"><Search size={18} /><input aria-label="Search learning paths" placeholder="Search subjects…" value={query} onChange={event => setQuery(event.target.value)} /></label></div>
          <div className="subject-toolbar"><div className="subject-tabs" aria-label="Filter learning paths">{CATEGORIES.map(category => <button key={category} aria-pressed={filter === category} onClick={() => setFilter(category)} className={filter === category ? 'active' : ''}>{category === 'All' ? 'All subjects' : category}{category === 'All' && <span>{LANGUAGES.length}</span>}</button>)}</div><span className="path-count" aria-live="polite">{filteredLanguages.length} subjects</span></div>
          <div className="subject-grid">{filteredLanguages.map(language => <article key={language.id} className={`subject-card subject-${language.category.toLowerCase()}`}>
            <div className="card-heading"><span className={`subject-icon ${language.color}`}>{language.icon}</span><span className="subject-category">{language.category}</span><span className="card-corner" aria-hidden="true" /></div>
            <h3>{language.name}</h3><p>{language.desc}</p>
            <Link className="roadmap-link" href={`/${language.id}/roadmap`}>View roadmap <ArrowUpRight size={18} /></Link>
            <div className="card-footer"><Link href={`/${language.id}/docs`}><BookOpen size={15} /> Resources</Link><Link href={`/${language.id}/chat`}><MessageCircle size={15} /> Study chat</Link></div>
          </article>)}</div>
          {filteredLanguages.length === 0 && <div className="search-empty"><Search size={28} /><h3>No subjects found.</h3><p>Try another subject or a different search.</p><button onClick={() => { setFilter('All'); setQuery(''); }} className="ink-button small">Show all subjects</button></div>}
        </section>

      </main>
      <footer className="site-footer"><Link href="/" className="wordmark"><BookOpen size={18} /> codelearner.</Link></footer>
    </div>
  );
}
