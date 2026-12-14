import React, { useEffect, useRef, useState } from "react";
import {
  Play,
  Pause,
  Rewind,
  FastForward,
  Sparkles,
  Volume2,
  VolumeX,
  ListMusic,
  MessageSquareQuote,
  Settings,
  Star,
  MoreHorizontal,
  ChevronDown,
  Zap,
  Trash2,
  Disc3,
  ArrowLeftRight,
  Radio,
  X,
} from "lucide-react";
import type {
  DeckId,
  DeckSnapshot,
  DjSettings,
  TrackItem,
  TransitionStyle,
} from "../types";
import { djEngine } from "../audio/djAudioEngine";

interface NowPlayingViewProps {
  deckA: DeckSnapshot;
  deckB: DeckSnapshot;
  activeDeck: DeckId;
  crossfader: number;
  masterVolume: number;
  queue: TrackItem[];
  settings: DjSettings;
  activeTransitionLabel: string;
  transitionInFlight: boolean;
  glowColor: string;
  pageBg: string;
  isStarred: boolean;
  roomCode: string | null;
  onToggleStar: (track: TrackItem) => void;
  onCollapse: () => void;
  onOpenPartyRoom: () => void;
}

type TopMode = "song" | "decks" | "tv";

function formatTime(sec: number): string {
  if (!Number.isFinite(sec) || sec < 0) return "0:00";
  const m = Math.floor(sec / 60);
  const s = Math.floor(sec % 60);
  return `${m}:${s.toString().padStart(2, "0")}`;
}

const STYLES: { id: TransitionStyle | "AUTO"; label: string }[] = [
  { id: "AUTO", label: "Auto (PikaDJ)" },
  { id: "REVERB_BLOOM", label: "Reverb Bloom" },
  { id: "DELAY_BLEND", label: "Delay Blend" },
  { id: "ECHO_FREEZE", label: "Echo Freeze" },
  { id: "TAPE_STOP", label: "Tape Stop" },
  { id: "TRANSPARENT", label: "Transparent" },
];

export const NowPlayingView: React.FC<NowPlayingViewProps> = ({
  deckA,
  deckB,
  activeDeck,
  crossfader,
  masterVolume,
  queue,
  settings,
  activeTransitionLabel,
  transitionInFlight,
  glowColor,
  pageBg,
  isStarred,
  roomCode,
  onToggleStar,
  onCollapse,
  onOpenPartyRoom,
}) => {
  const [topMode, setTopMode] = useState<TopMode>("song");
  const [showLyrics, setShowLyrics] = useState(false);
  const [showQueue, setShowQueue] = useState(false);
  const [showSettings, setShowSettings] = useState(false);
  const [lyrics, setLyrics] = useState<string | null>(null);
  const [lyricsLoading, setLyricsLoading] = useState(false);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  const current = activeDeck === "A" ? deckA : deckB;
  const standby = activeDeck === "A" ? deckB : deckA;
  const track = current.track;

  useEffect(() => {
    if (!showLyrics || !track?.id || track.localUrl) return;
    let cancelled = false;
    setLyricsLoading(true);
    fetch(`/api/lyrics/${encodeURIComponent(track.id)}`)
      .then((r) => r.json())
      .then((d) => {
        if (!cancelled) setLyrics(d.lyrics || null);
      })
      .catch(() => {
        if (!cancelled) setLyrics(null);
      })
      .finally(() => {
        if (!cancelled) setLyricsLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [showLyrics, track?.id, track?.localUrl]);

  // Party TV Canvas FFT Visualizer
  useEffect(() => {
    if (topMode !== "tv") return;
    let raf = 0;
    const draw = () => {
      const canvas = canvasRef.current;
      if (canvas) {
        const ctx = canvas.getContext("2d");
        if (ctx) {
          const w = canvas.width;
          const h = canvas.height;
          ctx.clearRect(0, 0, w, h);
          const spec = djEngine.getSpectrum();
          const bars = 40;
          const barW = w / bars;
          for (let i = 0; i < bars; i++) {
            const v = current.isPlaying ? spec[i % spec.length] : 20;
            const bh = Math.max(6, (v / 255) * (h * 0.85));
            const x = i * barW;
            const grad = ctx.createLinearGradient(0, h - bh, 0, h);
            grad.addColorStop(0, "#FA2D48");
            grad.addColorStop(1, "rgba(255, 255, 255, 0.2)");
            ctx.fillStyle = grad;
            ctx.beginPath();
            ctx.roundRect(x + 2, h - bh, Math.max(3, barW - 4), bh, 4);
            ctx.fill();
          }
        }
      }
      raf = requestAnimationFrame(draw);
    };
    raf = requestAnimationFrame(draw);
    return () => cancelAnimationFrame(raf);
  }, [topMode, current.isPlaying]);

  if (!track) {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center px-6 text-center">
        <button
          onClick={onCollapse}
          className="fixed top-4 left-4 w-10 h-10 rounded-full liquid-glass flex items-center justify-center"
        >
          <ChevronDown className="w-5 h-5" />
        </button>
        <div className="w-20 h-20 rounded-full liquid-glass flex items-center justify-center mb-4">
          <Disc3 className="w-9 h-9 text-[#FA2D48]" />
        </div>
        <h2 className="text-xl font-bold">Decks Standby</h2>
        <p className="text-sm text-white/60 max-w-sm mt-1.5">
          Pick any song or launch an AI Party Mix to start Auto-DJ playback.
        </p>
      </div>
    );
  }

  const dur = current.duration || track.durationSec || 200;
  const progressPct = Math.min(100, Math.max(0, (current.currentTime / Math.max(1, dur)) * 100));
  const hookStartPct = current.analysis
    ? Math.min(95, (current.analysis.hookStartSec / Math.max(1, dur)) * 100)
    : 25;
  const hookWidthPct = current.analysis
    ? Math.min(
        100 - hookStartPct,
        ((current.analysis.hookEndSec - current.analysis.hookStartSec) / Math.max(1, dur)) * 100
      )
    : 20;

  return (
    <div
      className="min-h-screen relative overflow-hidden pb-12"
      style={{
        background: `linear-gradient(180deg, ${pageBg} 0%, #101014 60%, #09090b 100%)`,
      }}
    >
      {/* Top Floating Chrome (matches PlayingUI.png) */}
      <div className="relative z-20 pt-4 px-4 flex items-center justify-between max-w-2xl mx-auto">
        <button
          onClick={onCollapse}
          className="w-9 h-9 rounded-full liquid-glass flex items-center justify-center"
          aria-label="Minimize player"
        >
          <ChevronDown className="w-5 h-5" />
        </button>

        <div className="liquid-glass rounded-full p-1 flex items-center gap-0.5">
          {(
            [
              { id: "song", label: "Song" },
              { id: "decks", label: "Dual Deck" },
              { id: "tv", label: "Party TV" },
            ] as { id: TopMode; label: string }[]
          ).map((m) => (
            <button
              key={m.id}
              onClick={() => setTopMode(m.id)}
              className={`px-3.5 py-1 rounded-full text-xs font-semibold transition ${
                topMode === m.id ? "bg-white/25 text-white shadow" : "text-white/65 hover:text-white"
              }`}
            >
              {m.label}
            </button>
          ))}
        </div>

        <button
          onClick={() => setShowSettings(true)}
          className="w-9 h-9 rounded-full liquid-glass flex items-center justify-center"
          aria-label="DJ & Audio Settings"
        >
          <Settings className="w-4 h-4" />
        </button>
      </div>

      {/* MODE 1: PikaMusic PlayingUI.png Full-Bleed Dissolving Player */}
      {topMode === "song" && (
        <div className="max-w-md mx-auto">
          {/* Full-bleed edge-to-edge artwork fading smoothly into dark surface */}
          <div className="relative -mt-14 h-[46vh] sm:h-[420px] w-full overflow-hidden">
            <img
              src={track.thumbnail}
              alt={track.title}
              className="w-full h-full object-cover"
            />
            <div
              className="absolute inset-0"
              style={{
                background: `linear-gradient(180deg, rgba(0,0,0,0.28) 0%, rgba(0,0,0,0) 35%, ${pageBg}99 78%, ${pageBg} 100%)`,
              }}
            />
          </div>

          <div className="relative z-10 px-6 -mt-6">
            {/* Title, Artist, Auto-DJ Subtitle + Star / More buttons (PlayingUI.png) */}
            <div className="flex items-start justify-between gap-3">
              <div className="min-w-0">
                <h2 className="text-[20px] font-bold text-white truncate leading-snug">
                  {track.title}
                </h2>
                <p className="text-[14px] text-white/75 truncate">
                  {track.artists.join(", ")}
                </p>
                <p className="text-[11px] text-white/55 mt-0.5 flex items-center gap-1.5">
                  <span>
                    {current.loading
                      ? "Auto-DJ · buffering..."
                      : current.analysis
                        ? `Auto-DJ · ${current.analysis.bpm} BPM · ${current.analysis.camelot} · ${activeTransitionLabel}`
                        : "Auto-DJ · analysing..."}
                  </span>
                </p>
                {current.error && (
                  <p className="text-xs text-rose-400 mt-1">{current.error}</p>
                )}
              </div>

              <div className="flex items-center gap-2 shrink-0 pt-1">
                <button
                  onClick={() => onToggleStar(track)}
                  className="w-9 h-9 rounded-full liquid-glass flex items-center justify-center"
                  aria-label="Favorite track"
                >
                  <Star
                    className={`w-4 h-4 ${
                      isStarred ? "fill-[#FA2D48] text-[#FA2D48]" : "text-white"
                    }`}
                  />
                </button>
                <button
                  onClick={() => setShowSettings(true)}
                  className="w-9 h-9 rounded-full liquid-glass flex items-center justify-center"
                  aria-label="More options"
                >
                  <MoreHorizontal className="w-4 h-4" />
                </button>
              </div>
            </div>

            {/* Scrubber + Centered Bitrate Pill (PlayingUI.png) */}
            <div className="mt-5">
              <div
                className="relative h-[5px] rounded-full bg-white/20 cursor-pointer overflow-hidden"
                onClick={(e) => {
                  const rect = e.currentTarget.getBoundingClientRect();
                  const ratio = (e.clientX - rect.left) / rect.width;
                  djEngine.seek(activeDeck, ratio * dur);
                }}
              >
                <div
                  className="absolute top-0 bottom-0 bg-amber-300/40"
                  style={{ left: `${hookStartPct}%`, width: `${hookWidthPct}%` }}
                  title="Hook / Best Part"
                />
                <div
                  className="absolute top-0 bottom-0 left-0 bg-white rounded-full"
                  style={{ width: `${progressPct}%` }}
                />
              </div>

              <div className="mt-2 flex items-center justify-between text-[11px] text-white/55">
                <span>{formatTime(current.currentTime)}</span>
                <button
                  onClick={() => djEngine.jumpToHook(activeDeck)}
                  className="liquid-pill px-2.5 py-0.5 rounded-full text-[10px] font-semibold text-white/85 flex items-center gap-1"
                  title="Tap to jump straight to Hook"
                >
                  <Zap className="w-2.5 h-2.5 text-amber-300 fill-amber-300" />
                  {current.bitrateKbps ? `${current.bitrateKbps} kbps · AAC` : "Auto-DJ"}
                </button>
                <span>-{formatTime(Math.max(0, dur - current.currentTime))}</span>
              </div>
            </div>

            {/* Cupertino Transport Controls + Golden Sparkle Badge (PlayingUI.png) */}
            <div className="mt-6 flex items-center justify-center gap-9">
              <button
                onClick={() => djEngine.seek(activeDeck, Math.max(0, current.currentTime - 15))}
                className="w-12 h-12 rounded-full flex items-center justify-center text-white active:scale-90 transition"
                aria-label="Rewind"
              >
                <Rewind className="w-8 h-8 fill-white" />
              </button>

              <button
                onClick={() => djEngine.togglePlay(activeDeck)}
                className="relative w-16 h-16 rounded-full flex items-center justify-center text-white active:scale-90 transition"
                aria-label={current.isPlaying ? "Pause" : "Play"}
              >
                {current.isPlaying ? (
                  <Pause className="w-11 h-11 fill-white" />
                ) : (
                  <Play className="w-11 h-11 fill-white ml-1" />
                )}
                {settings.autoDjEnabled && (
                  <Sparkles className="w-4 h-4 text-amber-400 fill-amber-400 absolute top-1 right-1" />
                )}
              </button>

              <button
                onClick={() => djEngine.skipNext()}
                className="w-12 h-12 rounded-full flex items-center justify-center text-white active:scale-90 transition"
                aria-label="Mix Next"
              >
                <FastForward className="w-8 h-8 fill-white" />
              </button>
            </div>

            {/* Speaker-to-Speaker Volume Bar (PlayingUI.png) */}
            <div className="mt-6 flex items-center gap-3">
              <VolumeX className="w-4 h-4 text-white/55 shrink-0" />
              <input
                type="range"
                min={0}
                max={1}
                step={0.01}
                value={masterVolume}
                onChange={(e) => djEngine.setMasterVolume(Number(e.target.value))}
                className="apple-slider flex-1"
              />
              <Volume2 className="w-4 h-4 text-white/55 shrink-0" />
            </div>

            {/* Bottom Utility Row: Lyrics / Output Device / Queue (PlayingUI.png) */}
            <div className="mt-6 flex items-center justify-between px-2">
              <button
                onClick={() => {
                  setShowQueue(false);
                  setShowLyrics(!showLyrics);
                }}
                className={`p-2 rounded-full ${showLyrics ? "text-[#FA2D48]" : "text-white/75"}`}
                aria-label="Lyrics"
              >
                <MessageSquareQuote className="w-5 h-5" />
              </button>

              <button
                onClick={onOpenPartyRoom}
                className="flex flex-col items-center text-white/75 hover:text-white"
              >
                <Radio className={`w-4 h-4 ${roomCode ? "text-[#FA2D48]" : ""}`} />
                <span className="text-[10px] mt-0.5 font-medium">
                  {roomCode ? `Party Room ${roomCode}` : "PikaDJ Audio"}
                </span>
              </button>

              <button
                onClick={() => {
                  setShowLyrics(false);
                  setShowQueue(!showQueue);
                }}
                className={`p-2 rounded-full ${showQueue ? "text-[#FA2D48]" : "text-white/75"}`}
                aria-label="Queue"
              >
                <ListMusic className="w-5 h-5" />
              </button>
            </div>

            {standby.track && (
              <div className="mt-4 liquid-glass rounded-2xl p-2.5 flex items-center gap-3">
                <img src={standby.track.thumbnail} alt="" className="w-9 h-9 rounded-lg object-cover" />
                <div className="min-w-0 flex-1">
                  <div className="text-[10px] text-sky-400 font-bold uppercase">
                    Cued on Deck {standby.id}
                  </div>
                  <div className="text-xs font-semibold truncate">{standby.track.title}</div>
                </div>
                <button
                  onClick={() => djEngine.skipNext()}
                  className="liquid-pill px-3 py-1 rounded-full text-xs font-bold"
                >
                  Mix Now
                </button>
              </div>
            )}

            {showLyrics && (
              <div className="mt-4 liquid-glass-dark rounded-3xl p-4 max-h-72 overflow-y-auto">
                <h3 className="text-xs font-bold uppercase tracking-wider text-white/55 mb-2">
                  Lyrics
                </h3>
                {lyricsLoading ? (
                  <p className="text-sm text-white/60 animate-pulse">Loading lyrics...</p>
                ) : lyrics ? (
                  <pre className="whitespace-pre-wrap font-sans text-sm leading-relaxed text-white/90">
                    {lyrics}
                  </pre>
                ) : (
                  <p className="text-sm text-white/55">Lyrics unavailable for this track.</p>
                )}
              </div>
            )}

            {showQueue && (
              <div className="mt-4 liquid-glass-dark rounded-3xl p-4 max-h-72 overflow-y-auto space-y-2">
                <div className="flex items-center justify-between">
                  <h3 className="text-xs font-bold uppercase tracking-wider text-white/55">
                    Up Next ({queue.length})
                  </h3>
                </div>
                {queue.length === 0 ? (
                  <p className="text-xs text-white/55 py-2">Queue is empty.</p>
                ) : (
                  queue.slice(0, 15).map((q, idx) => (
                    <div
                      key={`${q.id}-${idx}`}
                      className="flex items-center gap-2.5 p-1.5 rounded-xl hover:bg-white/10"
                    >
                      <img src={q.thumbnail} alt="" className="w-9 h-9 rounded-lg object-cover" />
                      <div
                        className="min-w-0 flex-1 cursor-pointer"
                        onClick={() => djEngine.playTrackNow(q)}
                      >
                        <div className="text-xs font-semibold truncate">{q.title}</div>
                        <div className="text-[11px] text-white/55 truncate">
                          {q.artists.join(", ")}
                        </div>
                      </div>
                      <button
                        onClick={() => djEngine.removeFromQueue(q.id)}
                        className="p-1.5 text-white/45 hover:text-rose-400"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  ))
                )}
              </div>
            )}
          </div>
        </div>
      )}

      {/* MODE 2: Dual-Deck Pro Mixer */}
      {topMode === "decks" && (
        <div className="mt-5 px-4 max-w-4xl mx-auto space-y-4">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {[deckA, deckB].map((d) => {
              const isA = d.id === "A";
              const isLive = activeDeck === d.id;
              return (
                <div
                  key={d.id}
                  className={`liquid-glass-dark rounded-3xl p-4 border ${
                    isLive ? "border-[#FA2D48]/50" : "border-white/10"
                  }`}
                >
                  <div className="flex items-center justify-between">
                    <span
                      className={`text-xs font-extrabold px-2.5 py-1 rounded-full ${
                        isA ? "bg-[#FA2D48]/20 text-[#FA2D48]" : "bg-sky-400/20 text-sky-300"
                      }`}
                    >
                      DECK {d.id} {isLive ? "· LIVE" : "· STANDBY"}
                    </span>
                    {d.analysis && (
                      <span className="text-xs text-white/75 font-mono">
                        {Math.round(d.analysis.bpm * d.playbackRate)} BPM · {d.analysis.camelot}
                      </span>
                    )}
                  </div>

                  <div className="mt-3 flex items-center gap-3.5">
                    <div
                      className={`w-16 h-16 rounded-full overflow-hidden border-2 border-white/20 shrink-0 spin-vinyl ${
                        d.isPlaying ? "" : "spin-paused"
                      }`}
                    >
                      {d.track?.thumbnail ? (
                        <img src={d.track.thumbnail} alt="" className="w-full h-full object-cover" />
                      ) : (
                        <div className="w-full h-full bg-white/10 flex items-center justify-center">
                          <Disc3 className="w-6 h-6 text-white/30" />
                        </div>
                      )}
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="font-bold text-sm truncate">
                        {d.track?.title || "Empty Deck"}
                      </div>
                      <div className="text-xs text-white/55 truncate">
                        {d.track?.artists.join(", ") || "Load from Home, Search, or Playlists"}
                      </div>
                      <div className="mt-2 flex items-center gap-2">
                        <button
                          onClick={() => djEngine.togglePlay(d.id)}
                          disabled={!d.track}
                          className="liquid-pill px-3 py-1 rounded-full text-xs font-semibold disabled:opacity-35"
                        >
                          {d.isPlaying ? "Pause" : "Play"}
                        </button>
                        {d.analysis && (
                          <button
                            onClick={() => djEngine.jumpToHook(d.id)}
                            className="liquid-pill px-2.5 py-1 rounded-full text-xs font-semibold text-amber-300"
                          >
                            Jump Hook
                          </button>
                        )}
                      </div>
                    </div>
                  </div>

                  <div className="mt-4 grid grid-cols-4 gap-2.5 text-center">
                    {[
                      { label: "HIGH", val: d.eqHigh, min: -18, max: 9, fn: (v: number) => djEngine.setEq(d.id, "high", v) },
                      { label: "MID", val: d.eqMid, min: -18, max: 9, fn: (v: number) => djEngine.setEq(d.id, "mid", v) },
                      { label: "LOW", val: d.eqLow, min: -24, max: 9, fn: (v: number) => djEngine.setEq(d.id, "low", v) },
                      { label: "FILTER", val: d.filter, min: -1, max: 1, step: 0.05, fn: (v: number) => djEngine.setFilter(d.id, v) },
                    ].map((ctl) => (
                      <div key={ctl.label}>
                        <div className="text-[10px] text-white/55 mb-1">{ctl.label}</div>
                        <input
                          type="range"
                          min={ctl.min}
                          max={ctl.max}
                          step={ctl.step || 0.5}
                          value={ctl.val}
                          onChange={(e) => ctl.fn(Number(e.target.value))}
                          className="apple-slider w-full"
                        />
                      </div>
                    ))}
                  </div>

                  <div className="mt-3 flex items-center gap-2 text-[11px] text-white/60">
                    <span>Tempo {Math.round(d.playbackRate * 100)}%</span>
                    <input
                      type="range"
                      min={0.85}
                      max={1.15}
                      step={0.01}
                      value={d.playbackRate}
                      onChange={(e) => djEngine.setPlaybackRate(d.id, Number(e.target.value))}
                      className="apple-slider flex-1"
                    />
                  </div>
                </div>
              );
            })}
          </div>

          <div className="liquid-glass-dark rounded-3xl p-4 space-y-4">
            <div className="flex items-center justify-between gap-3">
              <span className="text-xs font-extrabold text-[#FA2D48]">DECK A</span>
              <input
                type="range"
                min={0}
                max={1}
                step={0.01}
                value={crossfader}
                onChange={(e) => djEngine.setCrossfader(Number(e.target.value))}
                className="crossfader-slider flex-1"
              />
              <span className="text-xs font-extrabold text-sky-400">DECK B</span>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2">
              <button
                onClick={() => djEngine.skipNext()}
                disabled={transitionInFlight || queue.length === 0}
                className="px-4 py-2 rounded-full bg-white text-black font-bold text-xs flex items-center gap-1.5 disabled:opacity-40"
              >
                <ArrowLeftRight className="w-3.5 h-3.5" />
                <span>{transitionInFlight ? "Mixing..." : "Auto-Mix Next"}</span>
              </button>

              <div className="flex flex-wrap gap-1.5">
                {STYLES.map((s) => (
                  <button
                    key={s.id}
                    onClick={() => djEngine.updateSettings({ preferredStyle: s.id })}
                    className={`px-3 py-1 rounded-full text-xs font-medium ${
                      settings.preferredStyle === s.id
                        ? "liquid-pill-active text-white"
                        : "liquid-pill text-white/75"
                    }`}
                  >
                    {s.label}
                  </button>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* MODE 3: NAUX-Style Party TV / Projector Visualizer */}
      {topMode === "tv" && (
        <div className="mt-6 px-6 max-w-3xl mx-auto text-center space-y-6">
          <div className="relative mx-auto w-56 h-56 sm:w-64 sm:h-64 rounded-[36px] overflow-hidden liquid-glass shadow-2xl">
            <div
              className="absolute -inset-8 blur-3xl opacity-60 pointer-events-none"
              style={{ background: glowColor }}
            />
            <img src={track.thumbnail} alt="" className="relative w-full h-full object-cover" />
          </div>

          <div>
            <div className="inline-flex items-center gap-2 liquid-pill px-4 py-1 rounded-full text-xs font-bold text-amber-300 mb-2">
              <Sparkles className="w-3.5 h-3.5" />
              {current.analysis ? `${current.analysis.bpm} BPM · ${current.analysis.camelot}` : "Auto-DJ"}
              {roomCode ? ` · JOIN CODE: ${roomCode}` : ""}
            </div>
            <h2 className="text-3xl sm:text-4xl font-extrabold tracking-tight">{track.title}</h2>
            <p className="text-lg text-white/70 mt-1">{track.artists.join(", ")}</p>
          </div>

          <canvas ref={canvasRef} width={640} height={150} className="w-full h-36 rounded-3xl" />

          {queue[0] && (
            <div className="liquid-glass rounded-full px-5 py-2.5 inline-flex items-center gap-3 text-sm">
              <span className="text-white/55 text-xs uppercase font-bold">Up Next</span>
              <span className="font-semibold">{queue[0].title}</span>
              <span className="text-white/55">· {queue[0].artists[0]}</span>
            </div>
          )}
        </div>
      )}

      {/* DJ & Audio Settings Sheet Modal */}
      {showSettings && (
        <div
          className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-end sm:items-center justify-center p-3"
          onClick={() => setShowSettings(false)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-md liquid-glass-dark rounded-[28px] p-5 space-y-4"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-base font-bold">Auto-DJ &amp; Transition Settings</h3>
              <button
                onClick={() => setShowSettings(false)}
                className="w-8 h-8 rounded-full liquid-pill flex items-center justify-center"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-2">
              {[
                { key: "autoDjEnabled" as const, label: "Auto-DJ Mix" },
                { key: "hookFirstMode" as const, label: "Jump to Hook" },
                { key: "beatSyncEnabled" as const, label: "Beat-Sync Tempo" },
                { key: "creativeFxEnabled" as const, label: "Creative DSP FX" },
              ].map((opt) => (
                <button
                  key={opt.key}
                  onClick={() =>
                    djEngine.updateSettings({ [opt.key]: !settings[opt.key] })
                  }
                  className={`py-2.5 px-3 rounded-2xl text-xs font-bold ${
                    settings[opt.key] ? "liquid-pill-active text-white" : "liquid-pill text-white/75"
                  }`}
                >
                  {opt.label}: {settings[opt.key] ? "ON" : "OFF"}
                </button>
              ))}
            </div>

            <div>
              <div className="flex justify-between text-xs text-white/70 mb-1">
                <span>Crossfade Duration</span>
                <span>{settings.crossfadeSec}s</span>
              </div>
              <input
                type="range"
                min={3}
                max={16}
                step={1}
                value={settings.crossfadeSec}
                onChange={(e) =>
                  djEngine.updateSettings({ crossfadeSec: Number(e.target.value) })
                }
                className="apple-slider w-full"
              />
            </div>

            <div>
              <div className="flex justify-between text-xs text-white/70 mb-1">
                <span>Hook Play Window</span>
                <span>{settings.hookPlayDurationSec}s</span>
              </div>
              <input
                type="range"
                min={20}
                max={120}
                step={5}
                value={settings.hookPlayDurationSec}
                onChange={(e) =>
                  djEngine.updateSettings({ hookPlayDurationSec: Number(e.target.value) })
                }
                className="apple-slider w-full"
              />
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
