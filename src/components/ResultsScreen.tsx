import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Bookmark,
  Calendar,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Code2,
  Copy,
  Database,
  ExternalLink,
  FileText,
  Fingerprint,
  GitBranch,
  Globe,
  HelpCircle,
  Link2,
  Lock,
  Microscope,
  Share2,
  Shield,
  ShieldAlert,
  ShieldCheck,
  ShieldX,
  Smartphone,
  Verified,
  X,
} from 'lucide-react';
import { CookieBadge } from './VetoLogo';
import type {
  AndroguardInfo,
  EngineResult,
  FileReportResponse,
  PopularThreatClassification,
  ReportAttributes,
  Verdict,
} from '../types/virustotal';
import { formatEpochSeconds, formatFileSize, getAnalysisTotal, getVerdict } from '../utils/format';

const HELP_TEXTS = {
  VERDICT:
    'The overall verdict summarizes how many security engines flagged this item.\n' +
    '• No detections — none of the engines found anything suspicious.\n' +
    '• Suspicious — some engines notice unusual traits without a clear malware match.\n' +
    '• Threat detected — one or more engines recognize known malware or phishing.',
  BREAKDOWN:
    'How all engines split their votes.\n' +
    '• Malicious — recognized as a concrete threat.\n' +
    '• Suspicious — unusual behaviour, not clearly malicious.\n' +
    '• Harmless — explicitly classified as safe (mainly for URLs).\n' +
    '• Undetected — scanned without finding anything.\n' +
    '• Unsupported / Timeout — engine could not inspect this file type or took too long.',
  THREAT_CLASS:
    'Summary of the threat names reported by different engines.\n' +
    '• Suggested label — VirusTotal\'s consolidated name for the threat.\n' +
    '• Categories — broad kind of threat (e.g. trojan, adware, downloader).\n' +
    '• Family names — specific malware families the sample is linked to.',
  FILE_IDENTITY:
    'Basic facts VirusTotal detected from the file contents.\n' +
    '• Type & Magic — the true file format, independent of its filename.\n' +
    '• TrID — probabilistic format identification by byte signatures.\n' +
    '• Tags — notable traits such as "signed", "packed", or "apk".',
  URL:
    'Details gathered when VirusTotal fetched the web address.\n' +
    '• Final URL — where the link actually leads after any redirects.\n' +
    '• HTTP status — the web server\'s response code (e.g. 200 = OK, 404 = not found).\n' +
    '• Categories — how security vendors classify the site.',
  HASHES:
    'Cryptographic fingerprints of the file — unique IDs you can use to look it up elsewhere or to prove two files are identical. Click any value to copy it.\n' +
    '• SHA-256 / SHA-1 / MD5 — standard content hashes (SHA-256 is the strongest).\n' +
    '• SSDEEP / TLSH — "fuzzy" hashes that also match near-identical files.\n' +
    '• VHASH / Authentihash / Permhash — VirusTotal and signature/permission-based fingerprints.',
  HISTORY:
    'How long VirusTotal has known this item and what the community thinks.\n' +
    '• First seen / Last submitted / Last analysis — key dates.\n' +
    '• Times submitted / Unique sources — how often and by how many different submitters.\n' +
    '• Reputation — a score (negative = bad, positive = trusted).\n' +
    '• Community votes — harmless vs. malicious votes from VirusTotal users.',
  ANDROID:
    'Static analysis of the Android app via Androguard (without running it).\n' +
    '• Package / Main activity — the app\'s ID and entry screen.\n' +
    '• Version code — the app\'s internal build number.\n' +
    '• Min / Target SDK — the Android versions it supports and targets.',
  PERMISSIONS:
    'Android permissions the app requests. Highlighted entries are sensitive — they can access SMS, calls, contacts, location, camera, microphone or storage. Many dangerous permissions on an unknown app is a red flag.',
  SANDBOX:
    'Verdicts from automated sandboxes that actually ran the file in an isolated environment to watch its behaviour.\n' +
    '• Sandbox name — which analysis system produced the verdict.\n' +
    '• Category — its overall judgement (e.g. malicious).\n' +
    '• Malware names / classification — threats the sandbox observed at runtime.',
  YARA:
    'Community-contributed YARA rules that matched this file. Each rule is a pattern describing known malware or noteworthy traits.\n' +
    '• Rule name & description — what the rule looks for.\n' +
    '• Ruleset & author — where the rule comes from.',
  SIGNATURE:
    'Digital code-signing details: who signed the file and whether the signature is valid. A trusted, valid signature makes tampering less likely.',
  PE:
    'Internal structure of a Windows executable (PE format): its sections, imported libraries and header fields. Unusual imports or packed sections can hint at malicious behaviour.',
  EXIF:
    'Metadata embedded in the file by the tool that created it — for example author, software, camera model and timestamps.',
  ENGINES:
    'The individual verdict from each security vendor.\n' +
    '• Detections — engines that flagged this item as malicious or suspicious (with the threat name they used).\n' +
    '• The rest reported no threat, or could not scan this file type.',
  ADDITIONAL:
    'Every other field VirusTotal returned for this item that doesn\'t have a dedicated section above — shown exactly as the API delivered it, so nothing is hidden (e.g. packers, Sigma/IDS results, format-specific metadata, capabilities…).',
} as const;

const HANDLED_ATTR_KEYS = new Set([
  'last_analysis_stats',
  'last_analysis_results',
  'meaningful_name',
  'names',
  'size',
  'magic',
  'type_description',
  'type_extension',
  'type_tags',
  'tags',
  'trid',
  'md5',
  'sha1',
  'sha256',
  'ssdeep',
  'tlsh',
  'vhash',
  'authentihash',
  'permhash',
  'reputation',
  'total_votes',
  'first_submission_date',
  'last_submission_date',
  'last_analysis_date',
  'creation_date',
  'times_submitted',
  'unique_sources',
  'popular_threat_classification',
  'sandbox_verdicts',
  'crowdsourced_yara_results',
  'androguard',
  'signature_info',
  'pe_info',
  'exiftool',
  'url',
  'final_url',
  'title',
  'categories',
  'last_http_response_code',
  'last_http_response_content_length',
  'redirection_chain',
  'outgoing_links',
  'threat_names',
]);

interface ResultsScreenProps {
  report: FileReportResponse;
  label: string;
  isSaved: boolean;
  showHelp: boolean;
  onToggleSave: () => void;
  onBackClick: () => void;
}

export const ResultsScreen: React.FC<ResultsScreenProps> = ({
  report,
  label,
  isSaved,
  showHelp,
  onToggleSave,
  onBackClick,
}) => {
  const attr = useMemo(() => report.data.attributes || {}, [report.data.attributes]);
  const stats = attr.last_analysis_stats || {
    harmless: 0,
    malicious: 0,
    suspicious: 0,
    undetected: 0,
  };
  const total = getAnalysisTotal(stats);
  const verdict = getVerdict(stats);
  const isUrl = report.data.type === 'url' || Boolean(attr.url);
  const hasHashes = Boolean(
    attr.sha256 || attr.sha1 || attr.md5 || attr.ssdeep || attr.tlsh || attr.vhash
  );

  const [detailed, setDetailed] = useState(false);
  const [onlyDetections, setOnlyDetections] = useState(
    verdict === 'MALICIOUS' || verdict === 'SUSPICIOUS'
  );
  const [helpDialog, setHelpDialog] = useState<{ title: string; body: string } | null>(null);
  const [copiedMsg, setCopiedMsg] = useState<string | null>(null);

  const sortedEngines = useMemo(() => {
    const entries = Object.values(attr.last_analysis_results || {});
    return entries.sort((a, b) => {
      const rank = (c: string) => (c === 'malicious' ? 0 : c === 'suspicious' ? 1 : 2);
      const diff = rank(a.category) - rank(b.category);
      if (diff !== 0) return diff;
      return (a.engine_name || '').toLowerCase().localeCompare((b.engine_name || '').toLowerCase());
    });
  }, [attr.last_analysis_results]);

  const detectionEngines = useMemo(
    () => sortedEngines.filter((e) => e.category === 'malicious' || e.category === 'suspicious'),
    [sortedEngines]
  );

  const visibleEngines = useMemo(() => {
    if (!detailed) return detectionEngines;
    return onlyDetections ? detectionEngines : sortedEngines;
  }, [detailed, onlyDetections, detectionEngines, sortedEngines]);

  const extraAttributes = useMemo(() => {
    const out: Record<string, unknown> = {};
    for (const [k, v] of Object.entries(attr)) {
      if (!HANDLED_ATTR_KEYS.has(k) && v !== undefined && v !== null) {
        out[k] = v;
      }
    }
    return out;
  }, [attr]);

  const copyText = async (text: string, what: string) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedMsg(`Copied ${what}`);
      window.setTimeout(() => setCopiedMsg(null), 2000);
    } catch {
      setCopiedMsg('Copy failed');
      window.setTimeout(() => setCopiedMsg(null), 2000);
    }
  };

  const handleShare = async () => {
    const verdictText =
      verdict === 'MALICIOUS'
        ? 'MALICIOUS'
        : verdict === 'SUSPICIOUS'
          ? 'SUSPICIOUS'
          : verdict === 'SAFE'
            ? 'NO DETECTIONS'
            : 'NO VERDICT';
    const lines = [
      'Sentinel: Analysis report',
      `Verdict: ${verdictText}`,
      `Detections: ${stats.malicious} malicious / ${stats.suspicious} suspicious of ${total} engines`,
      attr.url ? `URL: ${attr.url}` : null,
      attr.meaningful_name ? `File: ${attr.meaningful_name}` : null,
      !attr.url ? `SHA-256: ${attr.sha256 || report.data.id}` : null,
      attr.popular_threat_classification?.suggested_threat_label
        ? `Label: ${attr.popular_threat_classification.suggested_threat_label}`
        : null,
    ].filter(Boolean);
    const text = lines.join('\n');

    if (navigator.share) {
      try {
        await navigator.share({ title: `Sentinel Report — ${label || 'Analysis'}`, text });
        return;
      } catch {
        // User cancelled or share unsupported, fall back to clipboard
      }
    }
    await copyText(text, 'report summary');
  };

  const vtGuiUrl = `https://www.virustotal.com/gui/${report.data.type || (isUrl ? 'url' : 'file')}/${report.data.id}`;

  const verdictStyle = getVerdictStyle(verdict);
  const heroTagline =
    attr.popular_threat_classification?.suggested_threat_label ||
    (total > 0 ? `${total} engines analyzed` : null);

  return (
    <div className="min-h-screen bg-[var(--vt-bg)] text-[var(--vt-on-bg)]">
      {/* Top App Bar */}
      <header className="sticky top-0 z-30 border-b border-[var(--vt-outline-variant)] bg-[var(--vt-surface)]/95 backdrop-blur-md">
        <div className="max-w-4xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            <button
              type="button"
              onClick={onBackClick}
              aria-label="Back to dashboard"
              className="p-2 rounded-xl hover:bg-[var(--vt-surface-high)] text-[var(--vt-on-surface)] transition-colors shrink-0"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <div className="min-w-0">
              <h1 className="text-base sm:text-lg font-extrabold truncate text-[var(--vt-on-surface)]">
                Analysis report
              </h1>
              {label && (
                <p className="text-xs text-[var(--vt-on-surface-variant)] truncate">{label}</p>
              )}
            </div>
          </div>

          <div className="flex items-center gap-1 shrink-0">
            <button
              type="button"
              onClick={onToggleSave}
              aria-label={isSaved ? 'Remove from saved' : 'Save scan'}
              title={isSaved ? 'Remove from saved' : 'Save scan'}
              className="p-2.5 rounded-xl hover:bg-[var(--vt-surface-high)] transition-colors"
            >
              <Bookmark
                className={`w-5 h-5 ${
                  isSaved
                    ? 'fill-[var(--vt-primary)] text-[var(--vt-primary)]'
                    : 'text-[var(--vt-on-surface-variant)]'
                }`}
              />
            </button>
            <button
              type="button"
              onClick={handleShare}
              aria-label="Share report"
              title="Share report"
              className="p-2.5 rounded-xl hover:bg-[var(--vt-surface-high)] text-[var(--vt-on-surface-variant)] transition-colors"
            >
              <Share2 className="w-5 h-5" />
            </button>
          </div>
        </div>
      </header>

      <main className="max-w-4xl mx-auto px-4 sm:px-6 py-6 space-y-5">
        {/* Quick vs Detailed Segmented Mode Toggle */}
        <div className="inline-flex p-1 rounded-xl bg-[var(--vt-surface-container)] border border-[var(--vt-outline-variant)]">
          <button
            type="button"
            onClick={() => setDetailed(false)}
            className={`px-4 py-2 rounded-lg text-sm font-bold transition-colors whitespace-nowrap ${
              !detailed
                ? 'bg-[var(--vt-surface)] text-[var(--vt-primary)] shadow-sm'
                : 'text-[var(--vt-on-surface-variant)] hover:text-[var(--vt-on-surface)]'
            }`}
          >
            Quick summary
          </button>
          <button
            type="button"
            onClick={() => setDetailed(true)}
            className={`px-4 py-2 rounded-lg text-sm font-bold transition-colors whitespace-nowrap ${
              detailed
                ? 'bg-[var(--vt-surface)] text-[var(--vt-primary)] shadow-sm'
                : 'text-[var(--vt-on-surface-variant)] hover:text-[var(--vt-on-surface)]'
            }`}
          >
            Detailed report
          </button>
        </div>

        {/* Verdict Hero */}
        <section
          className="rounded-3xl p-6 sm:p-7 border border-[var(--vt-outline-variant)]"
          style={{
            backgroundColor: verdictStyle.containerBg,
            color: verdictStyle.onContainer,
          }}
        >
          <div className="flex flex-col sm:flex-row sm:items-center gap-5">
            <div className="flex items-center gap-4 flex-1 min-w-0">
              <CookieBadge size={72}>
                <verdictStyle.Icon className="w-8 h-8 text-white" />
              </CookieBadge>
              <div className="min-w-0">
                <div className="flex items-center gap-2">
                  <h2 className="text-2xl sm:text-3xl font-extrabold tracking-tight">
                    {verdictStyle.title}
                  </h2>
                  {showHelp && (
                    <button
                      type="button"
                      onClick={() => setHelpDialog({ title: 'Verdict', body: HELP_TEXTS.VERDICT })}
                      aria-label="Help about verdict"
                      className="p-1 rounded-full opacity-75 hover:opacity-100"
                    >
                      <HelpCircle className="w-4 h-4" />
                    </button>
                  )}
                </div>
                <p className="text-sm opacity-90 mt-1">{verdictStyle.subtitle}</p>
                {heroTagline && (
                  <p className="text-xs font-mono font-semibold opacity-80 mt-2 truncate">
                    {heroTagline}
                  </p>
                )}
              </div>
            </div>

            {total > 0 && (
              <div className="sm:text-right shrink-0 border-t sm:border-t-0 pt-3 sm:pt-0 border-current/15">
                <div className="text-3xl sm:text-4xl font-extrabold tabular-nums">
                  {stats.malicious + stats.suspicious}
                  <span className="text-lg font-semibold opacity-75"> / {total}</span>
                </div>
                <div className="text-xs font-semibold opacity-80">flagged detections</div>
              </div>
            )}
          </div>
        </section>

        {/* Detection Breakdown */}
        <SectionCard
          title="Detection breakdown"
          icon={<Shield className="w-5 h-5 text-[var(--vt-primary)]" />}
          showHelp={showHelp}
          onHelp={() => setHelpDialog({ title: 'Detection breakdown', body: HELP_TEXTS.BREAKDOWN })}
        >
          <div className="space-y-3">
            <StatBar
              label="Malicious"
              value={stats.malicious || 0}
              max={Math.max(1, total)}
              colorVar="var(--vt-danger)"
            />
            <StatBar
              label="Suspicious"
              value={stats.suspicious || 0}
              max={Math.max(1, total)}
              colorVar="var(--vt-warning)"
            />
            <StatBar
              label="Harmless"
              value={stats.harmless || 0}
              max={Math.max(1, total)}
              colorVar="var(--vt-safe)"
            />
            <StatBar
              label="Undetected"
              value={stats.undetected || 0}
              max={Math.max(1, total)}
              colorVar="var(--vt-outline)"
            />
            {((stats['type-unsupported'] || 0) + (stats.timeout || 0) + (stats.failure || 0)) > 0 && (
              <div className="pt-1 text-xs text-[var(--vt-on-surface-variant)] tabular-nums">
                Unsupported: {stats['type-unsupported'] || 0} · Timeout:{' '}
                {(stats.timeout || 0) + (stats['confirmed-timeout'] || 0)} · Failure:{' '}
                {stats.failure || 0}
              </div>
            )}
          </div>
        </SectionCard>

        {/* Threat Classification */}
        {attr.popular_threat_classification && (
          <ThreatClassificationCard
            threat={attr.popular_threat_classification}
            showHelp={showHelp}
            onHelp={() =>
              setHelpDialog({ title: 'Threat classification', body: HELP_TEXTS.THREAT_CLASS })
            }
          />
        )}

        {/* URL or File Identity */}
        {isUrl ? (
          <UrlInfoCard
            attr={attr}
            detailed={detailed}
            showHelp={showHelp}
            onHelp={() => setHelpDialog({ title: 'URL details', body: HELP_TEXTS.URL })}
            onCopy={copyText}
          />
        ) : (
          <FileIdentityCard
            attr={attr}
            showHelp={showHelp}
            onHelp={() => setHelpDialog({ title: 'File identity', body: HELP_TEXTS.FILE_IDENTITY })}
          />
        )}

        {/* History & Community */}
        <SectionCard
          title="History & community"
          icon={<Calendar className="w-5 h-5 text-[var(--vt-tertiary)]" />}
          showHelp={showHelp}
          onHelp={() => setHelpDialog({ title: 'History & community', body: HELP_TEXTS.HISTORY })}
        >
          <div className="divide-y divide-[var(--vt-outline-variant)]/50">
            {attr.first_submission_date && (
              <KeyValueRow label="First seen" value={formatEpochSeconds(attr.first_submission_date)} />
            )}
            {attr.last_submission_date && (
              <KeyValueRow
                label="Last submitted"
                value={formatEpochSeconds(attr.last_submission_date)}
              />
            )}
            {attr.last_analysis_date && (
              <KeyValueRow
                label="Last analysis"
                value={formatEpochSeconds(attr.last_analysis_date)}
              />
            )}
            {attr.creation_date && (
              <KeyValueRow label="Creation date" value={formatEpochSeconds(attr.creation_date)} />
            )}
            {attr.times_submitted !== undefined && attr.times_submitted !== null && (
              <KeyValueRow label="Times submitted" value={`${attr.times_submitted}×`} />
            )}
            {attr.unique_sources !== undefined && attr.unique_sources !== null && (
              <KeyValueRow label="Unique sources" value={`${attr.unique_sources}`} />
            )}
            {attr.reputation !== undefined && attr.reputation !== null && (
              <KeyValueRow
                label="Reputation"
                value={attr.reputation > 0 ? `+${attr.reputation}` : String(attr.reputation)}
              />
            )}
            {attr.total_votes && (
              <KeyValueRow
                label="Community votes"
                value={`${attr.total_votes.harmless} harmless · ${attr.total_votes.malicious} malicious`}
              />
            )}
          </div>
        </SectionCard>

        {/* Detailed Mode Sections */}
        {detailed && (
          <>
            {hasHashes && (
              <SectionCard
                title="Hashes & signatures"
                subtitle="Click any value to copy"
                icon={<Fingerprint className="w-5 h-5 text-[var(--vt-primary)]" />}
                showHelp={showHelp}
                onHelp={() =>
                  setHelpDialog({ title: 'Hashes & signatures', body: HELP_TEXTS.HASHES })
                }
              >
                <div className="space-y-2.5">
                  <CopyableField
                    label="SHA-256"
                    value={attr.sha256 || report.data.id}
                    onCopy={copyText}
                  />
                  {attr.sha1 && <CopyableField label="SHA-1" value={attr.sha1} onCopy={copyText} />}
                  {attr.md5 && <CopyableField label="MD5" value={attr.md5} onCopy={copyText} />}
                  {attr.ssdeep && (
                    <CopyableField label="SSDEEP" value={attr.ssdeep} onCopy={copyText} />
                  )}
                  {attr.tlsh && <CopyableField label="TLSH" value={attr.tlsh} onCopy={copyText} />}
                  {attr.vhash && (
                    <CopyableField label="VHASH" value={attr.vhash} onCopy={copyText} />
                  )}
                  {attr.authentihash && (
                    <CopyableField
                      label="Authentihash"
                      value={attr.authentihash}
                      onCopy={copyText}
                    />
                  )}
                  {attr.permhash && (
                    <CopyableField label="Permhash" value={attr.permhash} onCopy={copyText} />
                  )}
                </div>
              </SectionCard>
            )}

            {attr.androguard && (
              <AndroidCard
                ag={attr.androguard}
                showHelp={showHelp}
                onHelp={(title, body) => setHelpDialog({ title, body })}
              />
            )}

            {attr.sandbox_verdicts && Object.keys(attr.sandbox_verdicts).length > 0 && (
              <SectionCard
                title="Sandbox verdicts"
                icon={<Microscope className="w-5 h-5 text-[var(--vt-secondary)]" />}
                showHelp={showHelp}
                onHelp={() =>
                  setHelpDialog({ title: 'Sandbox verdicts', body: HELP_TEXTS.SANDBOX })
                }
              >
                <div className="space-y-2.5">
                  {Object.entries(attr.sandbox_verdicts).map(([k, v]) => {
                    const isMal = (v.category || '').toLowerCase().includes('malicious');
                    return (
                      <div
                        key={k}
                        className="p-3.5 rounded-xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface-low)]"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="font-bold text-sm">{v.sandbox_name || k}</span>
                          {v.category && (
                            <span
                              className={`text-xs font-semibold ${
                                isMal ? 'text-[var(--vt-danger)]' : 'text-[var(--vt-safe)]'
                              }`}
                            >
                              {v.category}
                            </span>
                          )}
                        </div>
                        {v.malware_names && v.malware_names.length > 0 && (
                          <p className="text-xs font-mono mt-1 text-[var(--vt-on-surface)]">
                            {v.malware_names.join(', ')}
                          </p>
                        )}
                        {v.malware_classification && v.malware_classification.length > 0 && (
                          <p className="text-xs text-[var(--vt-on-surface-variant)] mt-1">
                            Classification: {v.malware_classification.join(', ')}
                          </p>
                        )}
                      </div>
                    );
                  })}
                </div>
              </SectionCard>
            )}

            {attr.crowdsourced_yara_results && attr.crowdsourced_yara_results.length > 0 && (
              <SectionCard
                title="Crowdsourced YARA"
                subtitle={`${attr.crowdsourced_yara_results.length} rules matched`}
                icon={<ShieldAlert className="w-5 h-5 text-[var(--vt-warning)]" />}
                showHelp={showHelp}
                onHelp={() =>
                  setHelpDialog({ title: 'Crowdsourced YARA', body: HELP_TEXTS.YARA })
                }
              >
                <div className="space-y-2.5">
                  {attr.crowdsourced_yara_results.map((yara, idx) => (
                    <div
                      key={`${yara.rule_name || 'rule'}-${idx}`}
                      className="p-3.5 rounded-xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface-low)] space-y-1"
                    >
                      <div className="font-mono font-bold text-sm">{yara.rule_name || 'Rule'}</div>
                      {yara.description && (
                        <p className="text-xs text-[var(--vt-on-surface)]">{yara.description}</p>
                      )}
                      <div className="text-xs text-[var(--vt-on-surface-variant)]">
                        {[yara.ruleset_name, yara.author ? `by ${yara.author}` : null]
                          .filter(Boolean)
                          .join(' · ')}
                      </div>
                    </div>
                  ))}
                </div>
              </SectionCard>
            )}

            {attr.signature_info && (
              <SectionCard
                title="Signature info"
                icon={<Verified className="w-5 h-5 text-[var(--vt-tertiary)]" />}
                showHelp={showHelp}
                onHelp={() =>
                  setHelpDialog({ title: 'Signature info', body: HELP_TEXTS.SIGNATURE })
                }
              >
                <JsonDetailList obj={attr.signature_info} />
              </SectionCard>
            )}

            {attr.pe_info && (
              <ExpandableCard
                title="PE file structure"
                icon={<Code2 className="w-5 h-5 text-[var(--vt-secondary)]" />}
                showHelp={showHelp}
                onHelp={() => setHelpDialog({ title: 'PE file structure', body: HELP_TEXTS.PE })}
              >
                <JsonDetailList obj={attr.pe_info} />
              </ExpandableCard>
            )}

            {attr.exiftool && (
              <ExpandableCard
                title="ExifTool metadata"
                icon={<FileText className="w-5 h-5 text-[var(--vt-secondary)]" />}
                showHelp={showHelp}
                onHelp={() => setHelpDialog({ title: 'ExifTool metadata', body: HELP_TEXTS.EXIF })}
              >
                <JsonDetailList obj={attr.exiftool} />
              </ExpandableCard>
            )}

            {Object.keys(extraAttributes).length > 0 && (
              <ExpandableCard
                title="Additional data"
                badge={`${Object.keys(extraAttributes).length}`}
                icon={<Database className="w-5 h-5 text-[var(--vt-secondary)]" />}
                showHelp={showHelp}
                onHelp={() =>
                  setHelpDialog({ title: 'Additional data', body: HELP_TEXTS.ADDITIONAL })
                }
              >
                <JsonDetailList obj={extraAttributes} />
              </ExpandableCard>
            )}
          </>
        )}

        {/* Engine Results */}
        {(detailed || detectionEngines.length > 0) && (
          <SectionCard
            title="Engine results"
            subtitle={`${sortedEngines.length} security vendors · ${detectionEngines.length} detections`}
            icon={<Shield className="w-5 h-5 text-[var(--vt-primary)]" />}
            showHelp={showHelp}
            onHelp={() => setHelpDialog({ title: 'Engine results', body: HELP_TEXTS.ENGINES })}
          >
            {detailed && (
              <div className="flex items-center gap-2 mb-4">
                <button
                  type="button"
                  onClick={() => setOnlyDetections(false)}
                  className={`px-3.5 py-1.5 rounded-lg text-xs font-bold border transition-colors ${
                    !onlyDetections
                      ? 'bg-[var(--vt-primary-container)] text-[var(--vt-on-primary-container)] border-transparent'
                      : 'border-[var(--vt-outline-variant)] text-[var(--vt-on-surface-variant)] hover:bg-[var(--vt-surface-high)]'
                  }`}
                >
                  All ({sortedEngines.length})
                </button>
                <button
                  type="button"
                  onClick={() => setOnlyDetections(true)}
                  className={`px-3.5 py-1.5 rounded-lg text-xs font-bold border transition-colors ${
                    onlyDetections
                      ? 'bg-[var(--vt-danger-container)] text-[var(--vt-on-danger-container)] border-transparent'
                      : 'border-[var(--vt-outline-variant)] text-[var(--vt-on-surface-variant)] hover:bg-[var(--vt-surface-high)]'
                  }`}
                >
                  Detections ({detectionEngines.length})
                </button>
              </div>
            )}

            {visibleEngines.length === 0 ? (
              <p className="text-sm text-[var(--vt-on-surface-variant)] py-2">
                No engines matched the current filter.
              </p>
            ) : (
              <div className="space-y-2 max-h-[520px] overflow-y-auto pr-1">
                {visibleEngines.map((engine) => (
                  <EngineRow key={engine.engine_name} engine={engine} />
                ))}
              </div>
            )}
          </SectionCard>
        )}

        {/* External VT link */}
        <a
          href={vtGuiUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="w-full aurora-bg text-white font-bold py-3.5 px-6 rounded-2xl inline-flex items-center justify-center gap-2 hover:opacity-95 transition-opacity"
        >
          <span>View full report on VirusTotal</span>
          <ExternalLink className="w-4 h-4" />
        </a>
      </main>

      {/* Help Modal */}
      {helpDialog && (
        <div
          className="fixed inset-0 z-50 bg-black/55 backdrop-blur-xs flex items-center justify-center p-4"
          onClick={() => setHelpDialog(null)}
        >
          <div
            className="max-w-md w-full rounded-3xl bg-[var(--vt-surface)] border border-[var(--vt-outline-variant)] p-6 space-y-4 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between gap-3">
              <h3 className="text-lg font-extrabold text-[var(--vt-on-surface)]">
                {helpDialog.title}
              </h3>
              <button
                type="button"
                onClick={() => setHelpDialog(null)}
                aria-label="Close help"
                className="p-1.5 rounded-xl hover:bg-[var(--vt-surface-high)]"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <p className="text-sm text-[var(--vt-on-surface-variant)] whitespace-pre-line leading-relaxed">
              {helpDialog.body}
            </p>
            <button
              type="button"
              onClick={() => setHelpDialog(null)}
              className="w-full py-2.5 rounded-xl bg-[var(--vt-primary-container)] text-[var(--vt-on-primary-container)] font-bold text-sm"
            >
              Got it
            </button>
          </div>
        </div>
      )}

      {/* Copy toast */}
      {copiedMsg && (
        <div className="fixed bottom-5 left-1/2 -translate-x-1/2 z-50 px-4 py-2 rounded-xl bg-[var(--vt-on-surface)] text-[var(--vt-surface)] text-xs font-semibold shadow-lg flex items-center gap-2">
          <Check className="w-3.5 h-3.5" />
          <span>{copiedMsg}</span>
        </div>
      )}
    </div>
  );
};

function getVerdictStyle(verdict: Verdict) {
  switch (verdict) {
    case 'MALICIOUS':
      return {
        containerBg: 'var(--vt-danger-container)',
        onContainer: 'var(--vt-on-danger-container)',
        Icon: ShieldX,
        title: 'Threat detected',
        subtitle: 'Multiple engines flag this as malicious.',
      };
    case 'SUSPICIOUS':
      return {
        containerBg: 'var(--vt-warning-container)',
        onContainer: 'var(--vt-on-warning-container)',
        Icon: ShieldAlert,
        title: 'Suspicious',
        subtitle: 'Some engines report suspicious behaviour.',
      };
    case 'SAFE':
      return {
        containerBg: 'var(--vt-safe-container)',
        onContainer: 'var(--vt-on-safe-container)',
        Icon: ShieldCheck,
        title: 'No detections',
        subtitle: 'No engine reported a threat.',
      };
    default:
      return {
        containerBg: 'var(--vt-surface-highest)',
        onContainer: 'var(--vt-on-surface)',
        Icon: Shield,
        title: 'No verdict',
        subtitle: 'No analysis results are available yet for this item.',
      };
  }
}

const SectionCard: React.FC<{
  title: string;
  subtitle?: string;
  icon: React.ReactNode;
  showHelp?: boolean;
  onHelp?: () => void;
  children: React.ReactNode;
}> = ({ title, subtitle, icon, showHelp, onHelp, children }) => (
  <section className="rounded-3xl bg-[var(--vt-surface)] border border-[var(--vt-outline-variant)] p-5 sm:p-6 space-y-4">
    <div className="flex items-start justify-between gap-3">
      <div className="flex items-center gap-3 min-w-0">
        <div className="p-2 rounded-xl bg-[var(--vt-surface-container)] shrink-0">{icon}</div>
        <div className="min-w-0">
          <h3 className="text-base font-extrabold text-[var(--vt-on-surface)]">{title}</h3>
          {subtitle && (
            <p className="text-xs text-[var(--vt-on-surface-variant)] mt-0.5">{subtitle}</p>
          )}
        </div>
      </div>
      {showHelp && onHelp && (
        <button
          type="button"
          onClick={onHelp}
          aria-label={`Help for ${title}`}
          className="p-1.5 rounded-full text-[var(--vt-on-surface-variant)] hover:bg-[var(--vt-surface-high)] transition-colors shrink-0"
        >
          <HelpCircle className="w-4 h-4" />
        </button>
      )}
    </div>
    <div>{children}</div>
  </section>
);

const ExpandableCard: React.FC<{
  title: string;
  badge?: string;
  icon: React.ReactNode;
  showHelp?: boolean;
  onHelp?: () => void;
  children: React.ReactNode;
}> = ({ title, badge, icon, showHelp, onHelp, children }) => {
  const [open, setOpen] = useState(false);
  return (
    <section className="rounded-3xl bg-[var(--vt-surface)] border border-[var(--vt-outline-variant)] p-5 sm:p-6">
      <div className="flex items-center justify-between gap-3">
        <button
          type="button"
          onClick={() => setOpen((o) => !o)}
          className="flex-1 flex items-center gap-3 text-left min-w-0"
        >
          <div className="p-2 rounded-xl bg-[var(--vt-surface-container)] shrink-0">{icon}</div>
          <div className="flex items-center gap-2 min-w-0">
            <h3 className="text-base font-extrabold text-[var(--vt-on-surface)] truncate">
              {title}
            </h3>
            {badge && (
              <span className="text-xs font-mono text-[var(--vt-on-surface-variant)]">
                ({badge})
              </span>
            )}
          </div>
        </button>
        <div className="flex items-center gap-1 shrink-0">
          {showHelp && onHelp && (
            <button
              type="button"
              onClick={onHelp}
              aria-label={`Help for ${title}`}
              className="p-1.5 rounded-full text-[var(--vt-on-surface-variant)] hover:bg-[var(--vt-surface-high)]"
            >
              <HelpCircle className="w-4 h-4" />
            </button>
          )}
          <button
            type="button"
            onClick={() => setOpen((o) => !o)}
            aria-label={open ? `Collapse ${title}` : `Expand ${title}`}
            className="p-1.5 rounded-xl hover:bg-[var(--vt-surface-high)] text-[var(--vt-on-surface-variant)]"
          >
            {open ? <ChevronUp className="w-5 h-5" /> : <ChevronDown className="w-5 h-5" />}
          </button>
        </div>
      </div>
      {open && <div className="mt-4 pt-4 border-t border-[var(--vt-outline-variant)]/50">{children}</div>}
    </section>
  );
};

const StatBar: React.FC<{
  label: string;
  value: number;
  max: number;
  colorVar: string;
}> = ({ label, value, max, colorVar }) => {
  const pct = Math.min(100, Math.max(0, Math.round((value / Math.max(1, max)) * 100)));
  return (
    <div className="space-y-1">
      <div className="flex items-center justify-between text-xs">
        <span className="font-semibold text-[var(--vt-on-surface)]">{label}</span>
        <span className="font-mono tabular-nums text-[var(--vt-on-surface-variant)]">{value}</span>
      </div>
      <div className="h-2 rounded-full bg-[var(--vt-surface-highest)] overflow-hidden">
        <div
          className="h-full rounded-full transition-all duration-300"
          style={{ width: `${pct}%`, backgroundColor: colorVar }}
        />
      </div>
    </div>
  );
};

const KeyValueRow: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <div className="py-2 flex items-baseline justify-between gap-4 text-sm">
    {label && (
      <span className="text-[var(--vt-on-surface-variant)] font-medium shrink-0">{label}</span>
    )}
    <span className="font-mono text-xs sm:text-sm text-[var(--vt-on-surface)] text-right break-all">
      {value || '—'}
    </span>
  </div>
);

const CopyableField: React.FC<{
  label: string;
  value: string;
  onCopy: (text: string, what: string) => void;
}> = ({ label, value, onCopy }) => (
  <button
    type="button"
    onClick={() => onCopy(value, label)}
    className="w-full text-left p-3 rounded-xl bg-[var(--vt-surface-low)] border border-[var(--vt-outline-variant)]/70 hover:border-[var(--vt-primary)] transition-colors flex items-center justify-between gap-3"
  >
    <div className="min-w-0">
      <div className="text-xs font-bold text-[var(--vt-on-surface-variant)]">{label}</div>
      <div className="text-xs font-mono text-[var(--vt-on-surface)] break-all mt-0.5">{value}</div>
    </div>
    <Copy className="w-4 h-4 text-[var(--vt-on-surface-variant)] shrink-0" />
  </button>
);

const ThreatClassificationCard: React.FC<{
  threat: PopularThreatClassification;
  showHelp: boolean;
  onHelp: () => void;
}> = ({ threat, showHelp, onHelp }) => (
  <SectionCard
    title="Threat classification"
    icon={<AlertTriangle className="w-5 h-5 text-[var(--vt-danger)]" />}
    showHelp={showHelp}
    onHelp={onHelp}
  >
    <div className="space-y-3">
      {threat.suggested_threat_label && (
        <KeyValueRow label="Suggested label" value={threat.suggested_threat_label} />
      )}
      {threat.popular_threat_category && threat.popular_threat_category.length > 0 && (
        <div>
          <div className="text-xs font-semibold text-[var(--vt-on-surface-variant)] mb-1">
            Categories
          </div>
          <div className="text-sm font-mono text-[var(--vt-danger)]">
            {threat.popular_threat_category.map((c) => `${c.value} (${c.count})`).join(' · ')}
          </div>
        </div>
      )}
      {threat.popular_threat_name && threat.popular_threat_name.length > 0 && (
        <div>
          <div className="text-xs font-semibold text-[var(--vt-on-surface-variant)] mb-1">
            Family names
          </div>
          <div className="text-sm font-mono text-[var(--vt-on-surface)]">
            {threat.popular_threat_name.map((c) => `${c.value} (${c.count})`).join(' · ')}
          </div>
        </div>
      )}
    </div>
  </SectionCard>
);

const FileIdentityCard: React.FC<{
  attr: ReportAttributes;
  showHelp: boolean;
  onHelp: () => void;
}> = ({ attr, showHelp, onHelp }) => (
  <SectionCard
    title="File identity"
    icon={<FileText className="w-5 h-5 text-[var(--vt-secondary)]" />}
    showHelp={showHelp}
    onHelp={onHelp}
  >
    <div className="space-y-3">
      <div className="divide-y divide-[var(--vt-outline-variant)]/50">
        {attr.meaningful_name && <KeyValueRow label="Name" value={attr.meaningful_name} />}
        {attr.type_description && <KeyValueRow label="Type" value={attr.type_description} />}
        {attr.type_extension && (
          <KeyValueRow label="Extension" value={`.${attr.type_extension}`} />
        )}
        <KeyValueRow label="Size" value={formatFileSize(attr.size)} />
        {attr.magic && <KeyValueRow label="Magic" value={attr.magic} />}
      </div>

      {attr.type_tags && attr.type_tags.length > 0 && (
        <div className="text-xs text-[var(--vt-on-surface-variant)]">
          Type tags: <span className="font-mono text-[var(--vt-on-surface)]">{attr.type_tags.join(' · ')}</span>
        </div>
      )}
      {attr.tags && attr.tags.length > 0 && (
        <div className="text-xs text-[var(--vt-on-surface-variant)]">
          Tags: <span className="font-mono text-[var(--vt-tertiary)]">{attr.tags.join(' · ')}</span>
        </div>
      )}
      {attr.trid && attr.trid.length > 0 && (
        <div className="space-y-2 pt-2">
          <div className="text-xs font-semibold text-[var(--vt-on-surface-variant)]">
            TrID analysis
          </div>
          {attr.trid.slice(0, 5).map((t, idx) => (
            <StatBar
              key={`${t.file_type}-${idx}`}
              label={t.file_type}
              value={Math.round(t.probability)}
              max={100}
              colorVar="var(--vt-secondary)"
            />
          ))}
        </div>
      )}
      {attr.names && attr.names.length > 1 && (
        <div className="pt-2">
          <div className="text-xs font-semibold text-[var(--vt-on-surface-variant)] mb-1">
            Other known names ({attr.names.length})
          </div>
          <ul className="space-y-0.5 text-xs font-mono text-[var(--vt-on-surface)]">
            {attr.names.slice(0, 8).map((n, i) => (
              <li key={`${n}-${i}`} className="truncate">
                • {n}
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  </SectionCard>
);

const UrlInfoCard: React.FC<{
  attr: ReportAttributes;
  detailed: boolean;
  showHelp: boolean;
  onHelp: () => void;
  onCopy: (text: string, what: string) => void;
}> = ({ attr, detailed, showHelp, onHelp, onCopy }) => {
  const categories = useMemo(
    () => Array.from(new Set(Object.values(attr.categories || {}))),
    [attr.categories]
  );

  return (
    <div className="space-y-4">
      <SectionCard
        title="URL details"
        icon={<Link2 className="w-5 h-5 text-[var(--vt-primary)]" />}
        showHelp={showHelp}
        onHelp={onHelp}
      >
        <div className="space-y-3">
          {attr.url && <CopyableField label="URL" value={attr.url} onCopy={onCopy} />}
          {attr.final_url && attr.final_url !== attr.url && (
            <CopyableField label="Final URL" value={attr.final_url} onCopy={onCopy} />
          )}
          <div className="divide-y divide-[var(--vt-outline-variant)]/50">
            {attr.title && <KeyValueRow label="Page title" value={attr.title} />}
            {attr.last_http_response_code !== undefined && attr.last_http_response_code !== null && (
              <KeyValueRow label="HTTP status" value={String(attr.last_http_response_code)} />
            )}
            {attr.last_http_response_content_length !== undefined &&
              attr.last_http_response_content_length !== null && (
                <KeyValueRow
                  label="Content length"
                  value={formatFileSize(attr.last_http_response_content_length)}
                />
              )}
          </div>
          {categories.length > 0 && (
            <div className="text-xs text-[var(--vt-on-surface-variant)]">
              Categories:{' '}
              <span className="text-[var(--vt-on-surface)] font-medium">
                {categories.join(' · ')}
              </span>
            </div>
          )}
          {attr.threat_names && attr.threat_names.length > 0 && (
            <div className="text-xs text-[var(--vt-on-surface-variant)]">
              Threat names:{' '}
              <span className="font-mono text-[var(--vt-danger)]">
                {attr.threat_names.join(' · ')}
              </span>
            </div>
          )}
        </div>
      </SectionCard>

      {detailed && attr.redirection_chain && attr.redirection_chain.length > 0 && (
        <ExpandableCard
          title="Redirection chain"
          badge={`${attr.redirection_chain.length}`}
          icon={<GitBranch className="w-5 h-5 text-[var(--vt-secondary)]" />}
        >
          <ul className="space-y-1 text-xs font-mono">
            {attr.redirection_chain.map((link, i) => (
              <li key={`${link}-${i}`} className="break-all">
                • {link}
              </li>
            ))}
          </ul>
        </ExpandableCard>
      )}

      {detailed && attr.outgoing_links && attr.outgoing_links.length > 0 && (
        <ExpandableCard
          title="Outgoing links"
          badge={`${attr.outgoing_links.length}`}
          icon={<Globe className="w-5 h-5 text-[var(--vt-secondary)]" />}
        >
          <ul className="space-y-1 text-xs font-mono">
            {attr.outgoing_links.slice(0, 40).map((link, i) => (
              <li key={`${link}-${i}`} className="truncate">
                • {link}
              </li>
            ))}
          </ul>
        </ExpandableCard>
      )}
    </div>
  );
};

const AndroidCard: React.FC<{
  ag: AndroguardInfo;
  showHelp: boolean;
  onHelp: (title: string, body: string) => void;
}> = ({ ag, showHelp, onHelp }) => {
  const perms = Object.keys(ag.Permissions || {});
  return (
    <div className="space-y-4">
      <SectionCard
        title="Android application info"
        icon={<Smartphone className="w-5 h-5 text-[var(--vt-primary)]" />}
        showHelp={showHelp}
        onHelp={() => onHelp('Android application info', HELP_TEXTS.ANDROID)}
      >
        <div className="divide-y divide-[var(--vt-outline-variant)]/50">
          {ag.Package && <KeyValueRow label="Package" value={ag.Package} />}
          {ag.main_activity && <KeyValueRow label="Main activity" value={ag.main_activity} />}
          {ag.internal_version !== undefined && ag.internal_version !== null && (
            <KeyValueRow label="Version code" value={String(ag.internal_version)} />
          )}
          {ag.MinSdkVersion !== undefined && ag.MinSdkVersion !== null && (
            <KeyValueRow label="Min SDK" value={String(ag.MinSdkVersion)} />
          )}
          {ag.TargetSdkVersion !== undefined && ag.TargetSdkVersion !== null && (
            <KeyValueRow label="Target SDK" value={String(ag.TargetSdkVersion)} />
          )}
        </div>
      </SectionCard>

      {perms.length > 0 && (
        <ExpandableCard
          title="Permissions"
          badge={`${perms.length}`}
          icon={<Lock className="w-5 h-5 text-[var(--vt-warning)]" />}
          showHelp={showHelp}
          onHelp={() => onHelp('Android permissions', HELP_TEXTS.PERMISSIONS)}
        >
          <div className="space-y-2">
            {perms.map((perm) => {
              const short = perm.split('.').pop() || perm;
              const upper = perm.toUpperCase();
              const dangerous =
                upper.includes('SMS') ||
                upper.includes('CALL') ||
                upper.includes('LOCATION') ||
                upper.includes('CONTACTS') ||
                upper.includes('CAMERA') ||
                upper.includes('RECORD_AUDIO') ||
                upper.includes('READ_PHONE') ||
                upper.includes('STORAGE');
              return (
                <div key={perm} className="flex items-start gap-2.5">
                  {dangerous ? (
                    <AlertTriangle className="w-4 h-4 text-[var(--vt-danger)] shrink-0 mt-0.5" />
                  ) : (
                    <Lock className="w-4 h-4 text-[var(--vt-on-surface-variant)] shrink-0 mt-0.5" />
                  )}
                  <div className="min-w-0">
                    <div className="text-xs font-bold text-[var(--vt-on-surface)]">{short}</div>
                    <div className="text-[11px] font-mono text-[var(--vt-on-surface-variant)] truncate">
                      {perm}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        </ExpandableCard>
      )}

      {ag.Activities && ag.Activities.length > 0 && (
        <ExpandableCard
          title="Activities"
          badge={`${ag.Activities.length}`}
          icon={<Code2 className="w-5 h-5 text-[var(--vt-secondary)]" />}
        >
          <ul className="space-y-1 text-xs font-mono">
            {ag.Activities.map((item) => (
              <li key={item} className="truncate">
                • {item}
              </li>
            ))}
          </ul>
        </ExpandableCard>
      )}

      {ag.Services && ag.Services.length > 0 && (
        <ExpandableCard
          title="Services"
          badge={`${ag.Services.length}`}
          icon={<Code2 className="w-5 h-5 text-[var(--vt-secondary)]" />}
        >
          <ul className="space-y-1 text-xs font-mono">
            {ag.Services.map((item) => (
              <li key={item} className="truncate">
                • {item}
              </li>
            ))}
          </ul>
        </ExpandableCard>
      )}

      {ag.Receivers && ag.Receivers.length > 0 && (
        <ExpandableCard
          title="Receivers"
          badge={`${ag.Receivers.length}`}
          icon={<Code2 className="w-5 h-5 text-[var(--vt-secondary)]" />}
        >
          <ul className="space-y-1 text-xs font-mono">
            {ag.Receivers.map((item) => (
              <li key={item} className="truncate">
                • {item}
              </li>
            ))}
          </ul>
        </ExpandableCard>
      )}

      {ag.Providers && ag.Providers.length > 0 && (
        <ExpandableCard
          title="Providers"
          badge={`${ag.Providers.length}`}
          icon={<Code2 className="w-5 h-5 text-[var(--vt-secondary)]" />}
        >
          <ul className="space-y-1 text-xs font-mono">
            {ag.Providers.map((item) => (
              <li key={item} className="truncate">
                • {item}
              </li>
            ))}
          </ul>
        </ExpandableCard>
      )}

      {ag.Libraries && ag.Libraries.length > 0 && (
        <ExpandableCard
          title="Native libraries"
          badge={`${ag.Libraries.length}`}
          icon={<Code2 className="w-5 h-5 text-[var(--vt-secondary)]" />}
        >
          <ul className="space-y-1 text-xs font-mono">
            {ag.Libraries.map((item) => (
              <li key={item} className="truncate">
                • {item}
              </li>
            ))}
          </ul>
        </ExpandableCard>
      )}

      {ag.certificate && (
        <ExpandableCard
          title="APK certificate"
          icon={<Verified className="w-5 h-5 text-[var(--vt-tertiary)]" />}
        >
          <JsonDetailList obj={ag.certificate} />
        </ExpandableCard>
      )}
    </div>
  );
};

const EngineRow: React.FC<{ engine: EngineResult }> = ({ engine }) => {
  const isMal = engine.category === 'malicious';
  const isSus = engine.category === 'suspicious';
  const isClean = engine.category === 'harmless' || engine.category === 'undetected';

  const resultLabel =
    engine.result ||
    (engine.category === 'type-unsupported'
      ? 'File type not supported'
      : engine.category === 'timeout'
        ? 'Timed out'
        : engine.category === 'failure'
          ? 'Analysis failed'
          : 'No threat detected');

  return (
    <div
      className="flex items-center justify-between gap-3 px-4 py-3 rounded-xl border border-[var(--vt-outline-variant)]/60"
      style={{
        backgroundColor: isMal
          ? 'color-mix(in srgb, var(--vt-danger-container) 45%, transparent)'
          : isSus
            ? 'color-mix(in srgb, var(--vt-warning-container) 45%, transparent)'
            : 'var(--vt-surface-low)',
      }}
    >
      <div className="flex items-center gap-3 min-w-0">
        {isMal ? (
          <ShieldX className="w-5 h-5 text-[var(--vt-danger)] shrink-0" />
        ) : isSus ? (
          <ShieldAlert className="w-5 h-5 text-[var(--vt-warning)] shrink-0" />
        ) : isClean ? (
          <CheckCircle2 className="w-5 h-5 text-[var(--vt-safe)] shrink-0" />
        ) : (
          <Shield className="w-5 h-5 text-[var(--vt-outline)] shrink-0" />
        )}
        <div className="min-w-0">
          <div className="text-sm font-bold text-[var(--vt-on-surface)] truncate">
            {engine.engine_name}
          </div>
          <div
            className={`text-xs truncate ${
              isMal
                ? 'font-mono text-[var(--vt-danger)] font-semibold'
                : isSus
                  ? 'font-mono text-[var(--vt-warning)] font-semibold'
                  : 'text-[var(--vt-on-surface-variant)]'
            }`}
          >
            {resultLabel}
          </div>
        </div>
      </div>
      {engine.engine_version && (
        <span className="text-[11px] font-mono text-[var(--vt-on-surface-variant)] shrink-0">
          {engine.engine_version}
        </span>
      )}
    </div>
  );
};

const JSON_MAX_DEPTH = 4;
const JSON_MAX_KEYS = 80;
const JSON_MAX_ARRAY = 25;

const JsonDetailList: React.FC<{ obj: Record<string, unknown>; depth?: number }> = ({
  obj,
  depth = 0,
}) => {
  const entries = Object.entries(obj);
  return (
    <div className="space-y-1.5" style={{ paddingLeft: depth > 0 ? 12 : 0 }}>
      {entries.slice(0, JSON_MAX_KEYS).map(([k, v]) => (
        <JsonNode key={k} label={prettifyKey(k)} value={v} depth={depth} />
      ))}
      {entries.length > JSON_MAX_KEYS && (
        <div className="text-xs text-[var(--vt-on-surface-variant)]">
          +{entries.length - JSON_MAX_KEYS} more fields
        </div>
      )}
    </div>
  );
};

const JsonNode: React.FC<{ label: string; value: unknown; depth: number }> = ({
  label,
  value,
  depth,
}) => {
  if (value === null || value === undefined) {
    return <KeyValueRow label={label} value="—" />;
  }
  if (typeof value === 'string' || typeof value === 'number' || typeof value === 'boolean') {
    return <KeyValueRow label={label} value={String(value) || '—'} />;
  }
  if (Array.isArray(value)) {
    if (value.length === 0) return <KeyValueRow label={label} value="—" />;
    const allPrimitives = value.every(
      (item) => typeof item === 'string' || typeof item === 'number' || typeof item === 'boolean'
    );
    if (allPrimitives) {
      const joined = value.slice(0, 12).map(String).join(', ');
      return (
        <KeyValueRow
          label={label}
          value={value.length > 12 ? `${joined} …` : joined}
        />
      );
    }
    if (depth < JSON_MAX_DEPTH) {
      return (
        <div className="py-1 space-y-1">
          <div className="text-xs font-bold text-[var(--vt-primary)]">
            {label} ({value.length})
          </div>
          <div className="pl-3 space-y-1 border-l border-[var(--vt-outline-variant)]">
            {value.slice(0, JSON_MAX_ARRAY).map((item, idx) => (
              <JsonNode key={idx} label={`#${idx + 1}`} value={item} depth={depth + 1} />
            ))}
            {value.length > JSON_MAX_ARRAY && (
              <div className="text-xs text-[var(--vt-on-surface-variant)]">
                +{value.length - JSON_MAX_ARRAY} more
              </div>
            )}
          </div>
        </div>
      );
    }
    return <KeyValueRow label={label} value={`${value.length} entries`} />;
  }
  if (typeof value === 'object') {
    const rec = value as Record<string, unknown>;
    const keys = Object.keys(rec);
    if (keys.length === 0) return <KeyValueRow label={label} value="—" />;
    if (depth < JSON_MAX_DEPTH) {
      return (
        <div className="py-1 space-y-1">
          <div className="text-xs font-bold text-[var(--vt-primary)]">{label}</div>
          <JsonDetailList obj={rec} depth={depth + 1} />
        </div>
      );
    }
    return <KeyValueRow label={label} value={`${keys.length} fields`} />;
  }
  return <KeyValueRow label={label} value={String(value)} />;
};

function prettifyKey(key: string): string {
  const spaced = key.replace(/_/g, ' ');
  return spaced.charAt(0).toUpperCase() + spaced.slice(1);
}
