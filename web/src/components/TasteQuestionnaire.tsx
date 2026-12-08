import { useState } from 'react';
import { ChevronRight, Sparkles } from 'lucide-react';

type Props = { onComplete: () => void };

const groups = [
  { key: 'genres', title: '01 — Which sounds do you naturally gravitate toward?', options: ['Indie pop','Dream pop','Alternative rock','R&B','Electronic','Folk','Jazz','Hip-hop'] },
  { key: 'moods', title: '02 — What should the music feel like?', options: ['Dreamy','Melancholic','Warm','Energetic','Calm','Euphoric','Reflective','Dark'] },
  { key: 'sounds', title: '03 — Which vocal and production details do you enjoy?', options: ['Soft vocals','Powerful vocals','Layered guitars','Piano-led','Electronic textures','Acoustic instruments','Strong bass','Experimental production'] }
] as const;

export default function TasteQuestionnaire({ onComplete }: Props) {
  const [answers, setAnswers] = useState<Record<string,string[]>>({ genres: [], moods: [], sounds: [] });
  const [novelty, setNovelty] = useState('A balance of both');
  const toggle = (group: string, value: string) => setAnswers(current => ({
    ...current, [group]: current[group].includes(value)
      ? current[group].filter(item => item !== value)
      : [...current[group], value]
  }));
  const finish = () => {
    localStorage.setItem('sonora:taste:genres', answers.genres.join(', '));
    localStorage.setItem('sonora:taste:moods', answers.moods.join(', '));
    localStorage.setItem('sonora:taste:sounds', answers.sounds.join(', '));
    localStorage.setItem('sonora:taste:novelty', novelty);
    localStorage.setItem('sonora:taste:complete', 'true');
    onComplete();
    window.location.reload();
  };
  return <section className="taste-onboarding" aria-labelledby="taste-title">
    <div className="taste-onboarding-head"><span className="section-kicker"><Sparkles size={13}/> FIRST, LET'S FIND YOUR SOUND</span><span className="taste-step">YOUR TASTE PROFILE</span></div>
    <h2 id="taste-title">A few questions. A more personal discovery.</h2>
    <p>Choose as many as you like. Your answers stay on this device and can be changed later.</p>
    {groups.map(group => <div className="taste-question" key={group.key}>
      <h3>{group.title}</h3><div className="taste-chips">{group.options.map(option =>
        <button type="button" key={option} className={answers[group.key].includes(option) ? 'taste-chip chosen' : 'taste-chip'} aria-pressed={answers[group.key].includes(option)} onClick={() => toggle(group.key, option)}>{option}</button>
      )}</div>
    </div>)}
    <div className="taste-question"><h3>04 — How adventurous should SONORA be?</h3><div className="taste-chips">
      {['Mostly familiar','A balance of both','Surprise me with unfamiliar sounds'].map(option => <button type="button" key={option} className={novelty===option?'taste-chip chosen':'taste-chip'} aria-pressed={novelty===option} onClick={()=>setNovelty(option)}>{option}</button>)}
    </div></div>
    <div className="taste-onboarding-foot"><span>Pick at least one genre or mood to begin.</span><button type="button" className="taste-submit" disabled={!answers.genres.length && !answers.moods.length} onClick={finish}>Build my taste profile <ChevronRight size={15}/></button></div>
  </section>;
}
