import { useEffect, useMemo, useState } from 'react';
import TasteQuestionnaire from './components/TasteQuestionnaire';
import {
  AudioLines, Bookmark, Check, ChevronDown, ChevronLeft, ChevronRight, Compass,
  Disc3, Headphones, Heart, Mail, Menu, Play, Search, Sparkles,
  Volume2, X
} from 'lucide-react';

type Track = {
  id: string; title: string; artist: string; genre: string; mood: string[];
  cover: string; year: string; duration: string; match: number; reason: string;
  story: string; sound: string; sourceNote: string; providerUrl?: string;
  signals?: { genre?: number; mood?: number; sound?: number; discovery?: number; known_artist?: boolean };
};

const tracks: Track[] = [
  {
    id: 'demo-1', title: 'The Quiet Between', artist: 'Mira Sol', genre: 'Indie alternative',
    mood: ['Dreamy', 'Atmospheric', 'Late night'],
    cover: 'https://images.unsplash.com/photo-1519608487953-e999c86e7455?auto=format&fit=crop&w=1400&q=85',
    year: '2024', duration: '3:42', match: 96,
    reason: 'Your taste profile leans toward spacious alternative production, intimate vocals and slow-building melodies. This demo pick brings those elements together without leaning on familiar chart sounds.',
    story: 'Artist background and recording details will appear here only after SONORA finds verifiable interviews, artist notes or release documentation. This sample story is intentionally marked as illustrative.',
    sound: 'Soft-focus guitar textures, restrained percussion and a vocal that sits close to the listener. The arrangement leaves room for the melody to unfold.',
    sourceNote: 'Illustrative demo content — not a verified artist or release.'
  },
  {
    id: 'demo-2', title: 'Paper Moons', artist: 'Northbound June', genre: 'Dream pop',
    mood: ['Hazy', 'Warm', 'Reflective'],
    cover: 'https://images.unsplash.com/photo-1470252649378-9c29740c9fa8?auto=format&fit=crop&w=1000&q=85',
    year: '2023', duration: '4:08', match: 92,
    reason: 'A close match for the hazy, melodic side of your profile, with a gentler tempo and layered atmosphere.',
    story: 'A researched artist story will be attached when reliable source material is available. This is placeholder copy for the interface.',
    sound: 'Airy synth layers, soft guitar and a patient rhythm section.',
    sourceNote: 'Illustrative demo content — not a verified artist or release.'
  },
  {
    id: 'demo-3', title: 'Blue Hour', artist: 'August Motel', genre: 'Alternative R&B',
    mood: ['Minimal', 'Nocturnal', 'Soulful'],
    cover: 'https://images.unsplash.com/photo-1519608487953-e999c86e7455?auto=format&fit=crop&w=1000&q=85',
    year: '2025', duration: '3:19', match: 89,
    reason: 'Your saved-music signals suggest you enjoy understated arrangements and expressive vocal performances.',
    story: 'SONORA will cite interviews and official artist material here rather than generating unsupported biography.',
    sound: 'Muted electronic percussion, warm low-end and a close, expressive vocal.',
    sourceNote: 'Illustrative demo content — not a verified artist or release.'
  }
];

function spotifySearchUrl(track: Pick<Track, 'title' | 'artist'>) {
  const search = encodeURIComponent(`${track.artist} ${track.title}`);
  return `https://open.spotify.com/search/${search}`;
}

function App() {
  const [active, setActive] = useState('Discover');
  const [introVisible, setIntroVisible] = useState(true);
  const [aboutOpen, setAboutOpen] = useState(false);
  const [selected, setSelected] = useState<Track>(tracks[0]);
  const [saved, setSaved] = useState<string[]>(() => JSON.parse(localStorage.getItem('sonora:saved') || '[]'));
  const [liked, setLiked] = useState<string[]>(() => JSON.parse(localStorage.getItem('sonora:liked') || '[]'));
  const [query, setQuery] = useState('');
  const [mobileNav, setMobileNav] = useState(false);
  const [catalogueTracks, setCatalogueTracks] = useState<Track[]>([]);
  const [catalogueStatus, setCatalogueStatus] = useState<'idle'|'loading'|'ready'|'empty'|'error'>('idle');
  const [catalogueMessage, setCatalogueMessage] = useState('');
  const [profileOpen, setProfileOpen] = useState(false);
  const [tasteSetupComplete, setTasteSetupComplete] = useState(() => localStorage.getItem('sonora:taste:complete') === 'true');
  const [reportOpen, setReportOpen] = useState(false);
  const [tasteGenres, setTasteGenres] = useState(() => localStorage.getItem('sonora:taste:genres') || '');
  const [tasteMoods, setTasteMoods] = useState(() => localStorage.getItem('sonora:taste:moods') || '');
  const [tasteSounds, setTasteSounds] = useState(() => localStorage.getItem('sonora:taste:sounds') || '');

  useEffect(() => { const timer = window.setTimeout(() => setIntroVisible(false), 2100); return () => window.clearTimeout(timer); }, []);

  useEffect(() => { localStorage.setItem('sonora:saved', JSON.stringify(saved)); }, [saved]);
  useEffect(() => { localStorage.setItem('sonora:liked', JSON.stringify(liked)); }, [liked]);
  useEffect(() => { localStorage.setItem('sonora:taste:genres', tasteGenres); }, [tasteGenres]);
  useEffect(() => { localStorage.setItem('sonora:taste:moods', tasteMoods); }, [tasteMoods]);
  useEffect(() => { localStorage.setItem('sonora:taste:sounds', tasteSounds); }, [tasteSounds]);

  useEffect(() => {
    const term = query.trim();
    if (term.length < 2) { setCatalogueTracks([]); setCatalogueStatus('idle'); setCatalogueMessage(''); return; }
    const controller = new AbortController();
    const timer = window.setTimeout(async () => {
      setCatalogueStatus('loading');
      try {
        const base = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8000';
        const profile = {
          genres: tasteGenres.split(',').map(x => x.trim()).filter(Boolean),
          moods: tasteMoods.split(',').map(x => x.trim()).filter(Boolean),
          descriptors: tasteSounds.split(',').map(x => x.trim()).filter(Boolean),
          known_artists: []
        };
        const response = await fetch(`${base}/v1/discover/search`, {
          method: 'POST', signal: controller.signal,
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ query: term, profile })
        });
        if (!response.ok) throw new Error('Catalogue search is temporarily unavailable.');
        const payload = await response.json();
        const mapped: Track[] = (payload.recommendations || []).map((item: any, index: number) => {
          const record = item.catalogue;
          return {
            id: String(record.id), title: record.title, artist: record.artist, genre: (record.genres || []).slice(0,2).join(' / ') || 'Genre not tagged',
            mood: ['Catalogue result'], cover: tracks[index % tracks.length].cover, year: record.release_date?.slice(0,4) || 'Release date unknown',
            duration: record.duration_ms ? `${Math.floor(record.duration_ms/60000)}:${String(Math.floor((record.duration_ms%60000)/1000)).padStart(2,'0')}` : 'Duration unknown',
            match: profile.genres.length || profile.moods.length || profile.descriptors.length ? item.match_score : 0,
            reason: item.why_recommended,
            signals: item.signals,
            story: 'No verified artist or recording story is available for this result yet. SONORA will only publish a creation story when it can attach reliable source evidence.',
            sound: 'Catalogue metadata found. SONORA has not yet verified musical characteristics for this recording.',
            sourceNote: 'Metadata supplied by MusicBrainz. Not a playable audio link.', providerUrl: record.provider_url
          };
        });
        setCatalogueTracks(mapped); if (mapped.length) setSelected(mapped[0]); setCatalogueStatus(mapped.length ? 'ready' : 'empty');
        setCatalogueMessage(mapped.length ? `${mapped.length} catalogue matches · MusicBrainz metadata` : 'No catalogue matches found. Try another title or artist.');
      } catch (error) {
        if ((error as Error).name !== 'AbortError') { setCatalogueStatus('error'); setCatalogueMessage('Could not reach the catalogue service. Start the SONORA API or check its deployment URL.'); setCatalogueTracks([]); }
      }
    }, 350);
    return () => { window.clearTimeout(timer); controller.abort(); };
  }, [query, tasteGenres, tasteMoods, tasteSounds]);

  const visibleTracks = useMemo(() => {
    const source = query.trim().length >= 2 ? catalogueTracks : tracks;
    const base = active === 'Your vault' ? source.filter(t => saved.includes(t.id)) : active === 'Liked songs' ? source.filter(t => liked.includes(t.id)) : source;
    return base.filter(t => (t.title + t.artist + t.genre).toLowerCase().includes(query.toLowerCase()));
  }, [active, saved, liked, query, catalogueTracks]);

  const toggle = (id: string, list: string[], setter: (v: string[]) => void) =>
    setter(list.includes(id) ? list.filter(x => x !== id) : [...list, id]);

  return (
    <div className="app-shell">
      {introVisible && <div className="sonora-intro" role="status" aria-label="SONORA loading"><div className="intro-orbit intro-orbit-one"/><div className="intro-orbit intro-orbit-two"/><div className="intro-mark"><AudioLines size={35} strokeWidth={1.35}/></div><div className="intro-wordmark">SONORA<span>.</span></div><div className="intro-tagline">DISCOVER DEEPER. LISTEN CLOSER.</div><div className="intro-progress"><i/></div></div>}
      <aside className={`sidebar ${mobileNav ? 'sidebar-open' : ''}`}>
        <div className="brand-lockup">
          <div className="brand-mark"><AudioLines size={21} strokeWidth={1.8}/></div>
          <span>SONORA<span className="brand-dot">.</span></span>
          <button className="icon-button mobile-close" onClick={() => setMobileNav(false)} aria-label="Close menu"><X size={18}/></button>
        </div>
        <div className="side-label">YOUR SPACE</div>
        <nav className="main-nav">
          <button className={active === 'Discover' ? 'nav-item active' : 'nav-item'} onClick={() => {setActive('Discover');setMobileNav(false)}}><Compass size={18}/> Discover <span className="nav-indicator"/></button>
          <button className={active === 'Your vault' ? 'nav-item active' : 'nav-item'} onClick={() => {setActive('Your vault');setMobileNav(false)}}><Bookmark size={18}/> Your vault <span className="nav-count">{saved.length || ''}</span></button>
          <button className={active === 'Liked songs' ? 'nav-item active' : 'nav-item'} onClick={() => {setActive('Liked songs');setMobileNav(false)}}><Heart size={18}/> Liked songs</button>
        </nav>
        <div className="side-divider"/>
        <div className="side-label">YOUR SOUND</div>
        <button className="taste-card" type="button" onClick={() => setProfileOpen(!profileOpen)} aria-expanded={profileOpen}>
          <div className="taste-icon"><Sparkles size={16}/></div>
          <div><strong>Taste profile</strong><span>{tasteGenres ? 'Your preferences are saved on this device' : 'Add a few preferences'}</span></div>
          <ChevronRight size={15} className="taste-arrow"/>
        </button>
        {profileOpen && <div className="taste-editor">
          <label>Genres <input value={tasteGenres} onChange={e=>setTasteGenres(e.target.value)} placeholder="indie pop, dream pop"/></label>
          <label>Moods <input value={tasteMoods} onChange={e=>setTasteMoods(e.target.value)} placeholder="dreamy, reflective"/></label>
          <label>Sounds <input value={tasteSounds} onChange={e=>setTasteSounds(e.target.value)} placeholder="layered guitars, soft vocals"/></label>
          <small>Separate preferences with commas. Stored only in this browser.</small>
        </div>}
        <div className="side-spacer"/>
        <div className="newsletter-mini">
          <div className="newsletter-icon"><Mail size={17}/></div>
          <strong>Your Daily Five.</strong><p>A personal briefing, right here in SONORA.</p><button onClick={() => {setActive('Discover');setTasteSetupComplete(false)}}>Refine your taste <ChevronRight size={14}/></button>
        </div>
        <div className="profile-row">
          <div className="avatar">S</div><div><strong>Listener</strong><span>Free account</span></div><ChevronDown size={15}/>
        </div>
      </aside>

      {mobileNav && <button className="nav-scrim" aria-label="Close navigation" onClick={() => setMobileNav(false)}/>}

      <main className="main-content">
        <header className="topbar">
          <button className="icon-button mobile-menu" onClick={() => setMobileNav(true)} aria-label="Open menu"><Menu size={20}/></button>
          <div className="breadcrumb">YOUR SPACE <span>/</span> <b>{active.toUpperCase()}</b></div>
          <div className="top-actions">
            <div className="search-box"><Search size={16}/><input value={query} onChange={e=>setQuery(e.target.value)} placeholder="Search real songs & artists..." aria-label="Search songs and artists" /><kbd>⌘ K</kbd></div>
            <a className="connect-button" href="https://open.spotify.com/" target="_blank" rel="noreferrer"><Disc3 size={16}/> Open Spotify</a>
          </div>
        </header>

        <div className="content-wrap">
          <section className="welcome-row">
            <div><div className="eyebrow"><span className="eyebrow-line"/> MONDAY'S EDITION <span className="eyebrow-line"/></div><h1>{active === 'Your vault' ? 'Kept close.' : active === 'Liked songs' ? 'Your kind of sound.' : <>A world of music<br/><em>waiting to be found.</em></>}</h1><p className="welcome-copy">Less scrolling. More <span>“how have I never heard this?”</span></p></div>
            <div className="edition-note"><span className="edition-spark">✳</span><span>CURATED FOR THE<br/><b>CURIOUS LISTENER</b></span></div>
          </section>

          {active === 'Discover' && !tasteSetupComplete && <TasteQuestionnaire onComplete={() => setTasteSetupComplete(true)} />}

          {active === 'Discover' && (
            <>
              <section className="feature-section">
                <div className="section-heading"><div><span className="section-kicker">THE ONE TO KNOW</span><h2>Today's hidden gem</h2></div><span className="issue-number">NO. 001 <span>—</span> THE DAILY FIND</span></div>
                <article className="feature-card">
                  <div className="feature-art-wrap"><img className="feature-art" src={selected.cover} alt="Atmospheric illustrative album artwork"/><div className="art-grain"/><div className="art-caption">SONORA<br/>DISCOVERY SERIES</div><div className="art-index">01 <span>/</span> 05</div></div>
                  <div className="feature-info">
                    <div className="feature-topline"><span className="match-pill"><Sparkles size={12}/> {selected.match ? `${selected.match}% TASTE MATCH` : 'CATALOGUE DISCOVERY'}</span><span className="muted-small">{selected.id.startsWith('musicbrainz:') ? 'CATALOGUE RESULT' : 'DEMO PICK'}</span></div>
                    <div className="track-meta">{selected.genre.toUpperCase()} <span>·</span> {selected.year}</div>
                    <h3>{selected.title}</h3><div className="artist-name">{selected.artist}</div>
                    <div className="mood-row">{selected.mood.map(m=><span key={m}>{m}</span>)}</div>
                    <div className="feature-rule"/>
                    <div className="why-block"><div className="why-icon"><Sparkles size={15}/></div><div><h4>Why we think you'll love it</h4><p>{selected.reason}</p></div></div>
                    <button className="report-toggle" type="button" onClick={()=>setReportOpen(!reportOpen)} aria-expanded={reportOpen}><span><Sparkles size={14}/> Open recommendation report</span><ChevronDown size={15}/></button>
                    {reportOpen && <div className="recommendation-report"><strong>WHY THIS SONG?</strong><p>{selected.reason}</p>{selected.signals && <div className="report-signals">{(['genre','mood','sound'] as const).map(key=><div key={key}><span>{key==='genre'?'Genre overlap':key==='mood'?'Mood overlap':'Sound-description overlap'}</span><b>{Math.round((selected.signals?.[key] || 0)*100)}%</b></div>)}</div>}<small>Based on your answers and available MusicBrainz metadata. SONORA does not claim to have analysed the audio. Missing metadata is not counted as a match.</small></div>}
                    <div className="feature-actions"><a className="listen-button spotify-listen" href={spotifySearchUrl(selected)} target="_blank" rel="noreferrer"><Disc3 size={15}/> Listen on Spotify</a>{selected.providerUrl && <a className="catalogue-link" href={selected.providerUrl} target="_blank" rel="noreferrer">MusicBrainz record</a>}<button className={saved.includes(selected.id)?'round-action selected':'round-action'} onClick={()=>toggle(selected.id,saved,setSaved)} aria-label="Save track">{saved.includes(selected.id)?<Check size={17}/>:<Bookmark size={17}/>}</button><button className={liked.includes(selected.id)?'round-action selected':'round-action'} onClick={()=>toggle(selected.id,liked,setLiked)} aria-label="Like track">{liked.includes(selected.id)?<Heart size={17} fill="currentColor"/>:<Heart size={17}/>}</button></div>

                  </div>
                </article>
              </section>

              {(query.trim().length >= 2 || catalogueMessage) && <div className="catalogue-status" role="status">{catalogueStatus === 'loading' ? 'Searching the music catalogue…' : catalogueMessage}</div>}

              <section className="discovery-section">
                <div className="section-heading compact"><div><span className="section-kicker">FOLLOW THE FEELING</span><h2>More worth discovering</h2></div><button className="text-link" onClick={()=>setQuery('')}>Explore all <ChevronRight size={15}/></button></div>
                <div className="track-grid">
                  {visibleTracks.filter(t=>t.id!==selected.id).map((track,i)=><article className="track-card" key={track.id}>
                    <button className="cover-button" onClick={()=>setSelected(track)}><img src={track.cover} alt="Illustrative album artwork"/><span className="cover-play"><Play size={17} fill="currentColor"/></span><span className="cover-number">0{i+2}</span></button>
                    <div className="track-card-info"><div className="track-card-top"><span>{track.genre}</span><button className={saved.includes(track.id)?'tiny-save saved':'tiny-save'} onClick={()=>toggle(track.id,saved,setSaved)} aria-label="Save">{saved.includes(track.id)?<Check size={15}/>:<Bookmark size={15}/>}</button></div><h3 onClick={()=>setSelected(track)}>{track.title}</h3><p>{track.artist}</p><div className="card-bottom"><span>{track.mood[0]} · {track.duration}</span><span className="match-small">{track.match ? `${track.match}% match` : 'Catalogue'}</span></div><a className="card-spotify-link" href={spotifySearchUrl(track)} target="_blank" rel="noreferrer"><Disc3 size={13}/> Listen on Spotify</a></div>
                  </article>)}
                  {visibleTracks.length===0 && <div className="empty-state">Nothing in this collection yet. Save a discovery to start your vault.</div>}
                </div>
              </section>
            </>
          )}

          {(active === 'Your vault' || active === 'Liked songs') && (
            <section className="discovery-section library-section"><div className="section-heading compact"><div><span className="section-kicker">YOUR COLLECTION</span><h2>{active}</h2></div><span className="issue-number">{visibleTracks.length} SAVED</span></div><div className="track-grid">{visibleTracks.map((track,i)=><article className="track-card" key={track.id}><button className="cover-button" onClick={()=>setSelected(track)}><img src={track.cover} alt="Illustrative album artwork"/><span className="cover-play"><Play size={17} fill="currentColor"/></span></button><div className="track-card-info"><span className="track-card-genre">{track.genre}</span><h3 onClick={()=>setSelected(track)}>{track.title}</h3><p>{track.artist}</p><div className="card-bottom"><span>{track.mood[0]}</span><button className="tiny-save saved" onClick={()=>toggle(track.id,active==='Liked songs'?liked:saved,active==='Liked songs'?setLiked:setSaved)}><X size={14}/></button></div><a className="card-spotify-link" href={spotifySearchUrl(track)} target="_blank" rel="noreferrer"><Disc3 size={13}/> Listen on Spotify</a></div></article>)}</div>{(active==='Liked songs'?liked.length:saved.length)===0&&<div className="empty-state">Your collection is waiting. Save a song that speaks to you.</div>}</section>
          )}

          <section className="newsletter-section" id="newsletter"><div className="newsletter-mark"><Sparkles size={21}/></div><div className="newsletter-copy"><span className="section-kicker">THE DAILY FIVE · INSIDE SONORA</span><h2>Your next five discoveries, in one place.</h2><p>A personal music briefing built from your taste profile. No email address and no external delivery service — just open SONORA and explore.</p></div><button className="digest-open" type="button" onClick={()=>{setActive('Discover');setTasteSetupComplete(false)}}>Refine my taste <ChevronRight size={15}/></button></section>
          <footer className="footer"><span>SONORA<span className="brand-dot">.</span> <small>MADE FOR THE MUSICALLY CURIOUS.</small></span><button className="developer-link" type="button" onClick={()=>setAboutOpen(true)}>ABOUT THE DEVELOPER <ChevronRight size={13}/></button><span>DISCOVER DEEPER. LISTEN CLOSER.</span></footer>
        </div>
      </main>

      <aside className="right-rail">
        <div className="rail-top"><span>YOUR LISTENING ROOM</span><button className="icon-button" aria-label="More options"><Volume2 size={17}/></button></div>
        <div className="rail-art"><img src={selected.cover} alt="Selected discovery artwork"/><div className="rail-art-overlay"><span>NOW EXPLORING</span><AudioLines size={19}/></div></div>
        <div className="rail-track"><span className="section-kicker">ON YOUR RADAR</span><h3>{selected.title}</h3><p>{selected.artist}</p><div className="rail-moods">{selected.mood.map(m=><span key={m}>{m}</span>)}</div></div>
        <div className="rail-divider"/>
        <div className="rail-insight"><div className="rail-insight-head"><Sparkles size={15}/><span>THE SONORA NOTE</span></div><p>{selected.sound}</p><div className="sound-bars">{Array.from({length:26},(_,i)=><i key={i} style={{height:`${12+((i*17+selected.id.length*11)%31)}px`}}/>)}</div><span className="rail-caption">A LITTLE CONTEXT FOR YOUR NEXT LISTEN</span></div>
        <div className="rail-bottom"><div className="mini-stat"><span>DISCOVERED</span><b>01 <small>/ 05</small></b></div><div className="mini-stat"><span>YOUR MATCH</span><b>{selected.match || '—'}<small>{selected.match ? '%' : ' n/a'}</small></b></div></div>
        <div className="rail-footnote"><Headphones size={14}/> Good things take a little listening.</div>
      </aside>
      {aboutOpen && <div className="about-backdrop" role="presentation" onClick={()=>setAboutOpen(false)}><section className="about-panel" role="dialog" aria-modal="true" aria-labelledby="about-title" onClick={e=>e.stopPropagation()}><button className="about-close" type="button" onClick={()=>setAboutOpen(false)} aria-label="Close developer information"><X size={18}/></button><div className="about-emblem"><AudioLines size={25}/></div><span className="section-kicker">THE PERSON BEHIND THE PROJECT</span><h2 id="about-title">A note from the developer.</h2><p className="about-name">Dhruv</p><p className="about-copy">I started SONORA with a simple idea: finding music should feel personal, thoughtful and exciting again. This project is my attempt to build a quieter kind of discovery experience—one that learns what you love, helps you explore beyond it, and explains why each song found its way to you.</p><p className="about-signoff">Thanks for listening, and for being part of the journey.</p><span className="about-credit">DESIGNED & BUILT WITH CURIOSITY · SONORA</span></section></div>}
    </div>
  );
}

export default App;
