import { useState } from 'react'
import { Link } from 'react-router-dom'
import './LandingPage.css'

/**
 * EN: Public, responsive marketing experience. No authentication or API calls required.
 * ES: Página comercial pública y adaptable; no necesita autenticación ni llamadas a la API.
 */
const capabilities = [
  { number: '01', icon: '▦', title: 'Intelligent scheduling', description: 'Plan shifts, assign the right personnel, manage open shifts and handle last-minute coverage changes.', tags: ['Shift planning', 'Coverage', 'Swap requests'] },
  { number: '02', icon: '◉', title: 'Command center', description: 'Give your operations team a central view of active assignments, site activity and issues that need attention.', tags: ['Live operations', 'Site visibility'] },
  { number: '03', icon: '◷', title: 'Time & attendance', description: 'Bring clock-in, clock-out and timesheet review into a consistent operational workflow.', tags: ['Timekeeping', 'Timesheets'] },
  { number: '04', icon: '▤', title: 'Payroll & invoicing', description: 'Connect approved work records to payroll preparation, billing and financial reporting.', tags: ['Payroll', 'Client billing'] },
  { number: '05', icon: '⬡', title: 'Compliance & training', description: 'Keep employee credentials, required training and workforce documentation organized.', tags: ['Credentials', 'Training'] },
  { number: '06', icon: '↗', title: 'Client visibility', description: 'Provide clients with a dedicated portal for relevant information about their security services.', tags: ['Client portal', 'Reporting'] },
]

const workflow = [
  { step: '01', title: 'Plan', description: 'Set up locations, shifts and staffing requirements.' },
  { step: '02', title: 'Deploy', description: 'Assign guards and coordinate coverage across sites.' },
  { step: '03', title: 'Operate', description: 'Track attendance and day-to-day field activity.' },
  { step: '04', title: 'Review', description: 'Use operational records to support payroll, billing and reporting.' },
]

const audiences = [
  { icon: '⌘', title: 'Operations managers', text: 'Keep scheduling, site coverage and day-to-day decisions in one place.' },
  { icon: '◈', title: 'Field supervisors', text: 'Stay connected to teams and the activity happening across assigned sites.' },
  { icon: '♧', title: 'Security officers', text: 'Access work-related information and supported self-service workflows.' },
  { icon: '▣', title: 'Business administrators', text: 'Bring employee records, timekeeping, payroll and billing closer together.' },
]

const questions = [
  { q: 'What is GuardCommand?', a: 'GuardCommand is a workforce and operations management platform designed for private security companies. It connects scheduling, time and attendance, field operations and business administration.' },
  { q: 'Can GuardCommand support multiple sites and clients?', a: 'The platform is structured around companies, clients, branches and operational sites, making it suitable for organizations coordinating work across different locations.' },
  { q: 'Is GuardCommand available on mobile?', a: 'GuardCommand includes a mobile application alongside its web experience. Exact availability and supported mobile features should be confirmed before a commercial rollout.' },
  { q: 'Does it include payroll and billing workflows?', a: 'Yes. The platform includes modules for timesheets, payroll operations, invoicing and related reporting. Specific calculations and integrations depend on configuration and deployment.' },
  { q: 'How can my company get started?', a: 'If your organization already has access, use Sign in. Demo requests and public onboarding can be connected once the commercial contact process is configured.' },
]

const chartHeights = [31, 47, 41, 59, 50, 72, 61, 83, 67, 88, 78, 96]

function Brand({ inverse = false }: { inverse?: boolean }) {
  return <Link className={`gcl-brand ${inverse ? 'gcl-brand-inverse' : ''}`} to="/" aria-label="GuardCommand home"><span className="gcl-brand-mark">G<span>✦</span></span><span>Guard<span>Command</span><small>SECURITY OPERATIONS PLATFORM</small></span></Link>
}

/** EN/ES: Demo-only dashboard illustration. Values are not production metrics. */
function ProductPreview() {
  return <div className="gcl-product-frame" aria-label="Conceptual preview of the GuardCommand operations dashboard">
    <div className="gcl-window"><span/><span/><span/><p>app.guardcommand / operations</p><span className="gcl-window-demo">PRODUCT CONCEPT</span></div>
    <div className="gcl-app-shell">
      <aside className="gcl-app-sidebar"><div className="gcl-app-mini-brand">G</div>{['▦', '◉', '◷', '▤', '▣'].map((v, i) => <div className={i === 1 ? 'gcl-sidebar-active' : ''} key={i}>{v}</div>)}</aside>
      <div className="gcl-app-content"><div className="gcl-app-heading"><div><small>OPERATIONS / OVERVIEW</small><h3>Command center</h3><p>One clear view of your operations</p></div><span className="gcl-app-live"><i/> Overview</span></div>
        <div className="gcl-app-metrics"><div><small>Active shifts</small><strong>128</strong><span>Today</span></div><div><small>Site coverage</small><strong>98.4%</strong><span>Illustrative</span></div><div><small>Active sites</small><strong>24</strong><span>Monitored</span></div></div>
        <div className="gcl-app-bottom"><div className="gcl-app-activity"><div className="gcl-widget-title">Workforce activity <span>Last 12 hours</span></div><div className="gcl-bars">{chartHeights.map((h, i) => <span key={i} style={{ height: `${h}%` }} />)}</div><div className="gcl-chart-labels"><span>06:00</span><span>12:00</span><span>18:00</span></div></div><div className="gcl-app-status"><div className="gcl-widget-title">Site status</div>{[['North District', 'Covered'], ['Central Plaza', 'Covered'], ['West Campus', 'Review']].map(([site, status]) => <div className="gcl-site" key={site}><span className={status === 'Review' ? 'gcl-site-amber' : ''}/><b>{site}</b><small>{status}</small></div>)}</div></div>
      </div>
    </div><div className="gcl-preview-caption">Illustrative product interface · Sample data only</div>
  </div>
}

export function LandingPage() {
  const [menuOpen, setMenuOpen] = useState(false)
  const [openQuestion, setOpenQuestion] = useState<number | null>(0)
  const closeMenu = () => setMenuOpen(false)
  return <div className="gcl-page" id="top">
    <div className="gcl-announcement"><span className="gcl-announcement-dot"/> A smarter way to run security operations <a href="#platform">Explore the platform <span aria-hidden="true">↗</span></a></div>
    <header className="gcl-header"><div className="gcl-container gcl-header-inner"><Brand/><nav className={menuOpen ? 'gcl-navigation gcl-navigation-open' : 'gcl-navigation'} aria-label="Main navigation"><a href="#platform" onClick={closeMenu}>Platform</a><a href="#how-it-works" onClick={closeMenu}>How it works</a><a href="#solutions" onClick={closeMenu}>Solutions</a><a href="#faq" onClick={closeMenu}>FAQ</a><Link to="/login" onClick={closeMenu} className="gcl-mobile-signin">Sign in</Link></nav><div className="gcl-header-actions"><Link to="/login" className="gcl-signin">Sign in <span>↗</span></Link><a href="#platform" className="gcl-btn gcl-btn-small gcl-btn-dark">Explore platform <span>↗</span></a></div><button className="gcl-menu-toggle" aria-expanded={menuOpen} aria-label={menuOpen ? 'Close menu' : 'Open menu'} onClick={() => setMenuOpen(!menuOpen)}>{menuOpen ? '✕' : '☰'}</button></div></header>
    <main>
      <section className="gcl-hero"><div className="gcl-hero-grid"/><div className="gcl-container gcl-hero-inner"><div className="gcl-hero-copy"><div className="gcl-eyebrow"><span/> BUILT FOR MODERN SECURITY COMPANIES</div><h1>Take command of <em>every operation.</em></h1><p className="gcl-hero-description">From the first shift assignment to the final report, GuardCommand brings your people, locations and business workflows into one connected platform.</p><div className="gcl-hero-actions"><a className="gcl-btn gcl-btn-accent" href="#platform">Explore capabilities <span>↗</span></a><a className="gcl-btn gcl-btn-ghost" href="#how-it-works">See how it works <span>→</span></a></div><div className="gcl-hero-proof"><span><b>✓</b> Built for security teams</span><span><b>✓</b> Web & mobile workflows</span><span><b>✓</b> End-to-end visibility</span></div></div><ProductPreview/></div><div className="gcl-container gcl-hero-bottom"><span>ONE PLATFORM. EVERY PART OF YOUR OPERATION.</span><div>WORKFORCE <i/> OPERATIONS <i/> COMPLIANCE <i/> BUSINESS</div></div></section>
      <section className="gcl-intro gcl-section"><div className="gcl-container gcl-intro-layout"><div><span className="gcl-section-label">THE BIG PICTURE / 01</span><h2>Security operations are complex. <em>Your software shouldn't be.</em></h2></div><div><p>Spreadsheets, disconnected tools and scattered communication make it harder to stay ahead. GuardCommand is designed to bring the essential pieces together, giving your team a clearer picture of what's happening and what comes next.</p><a href="#platform" className="gcl-text-link">Discover the platform <span>↗</span></a></div></div></section>
      <section id="platform" className="gcl-section gcl-platform"><div className="gcl-container"><div className="gcl-section-heading"><div><span className="gcl-section-label">THE PLATFORM / 02</span><h2>Everything connected.<br/><em>Nothing overlooked.</em></h2></div><p>Purpose-built capabilities for the teams that keep security businesses running, from the field to the back office.</p></div><div className="gcl-feature-grid">{capabilities.map(feature => <article className="gcl-feature" key={feature.number}><div className="gcl-feature-top"><span className="gcl-feature-icon">{feature.icon}</span><span className="gcl-feature-number">{feature.number} / 06</span></div><h3>{feature.title}</h3><p>{feature.description}</p><div className="gcl-feature-tags">{feature.tags.map(tag => <span key={tag}>{tag}</span>)}</div></article>)}</div></div></section>
      <section className="gcl-spotlight gcl-section"><div className="gcl-container gcl-spotlight-layout"><div><span className="gcl-section-label">A CLEARER VIEW / 03</span><h2>Your entire operation. <em>In focus.</em></h2><p>Make decisions with a connected view of staffing, site activity and operational workflows. Give your office and field teams the context they need to stay aligned.</p><div className="gcl-spotlight-points"><div><span>01</span><div><b>Know what's happening</b><p>Follow active shifts, coverage and operational activity.</p></div></div><div><span>02</span><div><b>Respond with context</b><p>Make adjustments when assignments or requirements change.</p></div></div><div><span>03</span><div><b>Keep the business moving</b><p>Carry reliable operational records into administrative processes.</p></div></div></div></div><div className="gcl-spotlight-visual"><div className="gcl-spotlight-card"><small>OPERATIONS WORKFLOW</small><div className="gcl-workflow-row"><span>01</span><div><b>Schedule published</b><small>Workforce planning</small></div><strong>✓</strong></div><div className="gcl-workflow-row"><span>02</span><div><b>Guard assigned</b><small>Deployment & coverage</small></div><strong>✓</strong></div><div className="gcl-workflow-row"><span>03</span><div><b>Shift activity</b><small>Field operations</small></div><strong>↗</strong></div><div className="gcl-workflow-row"><span>04</span><div><b>Hours reviewed</b><small>Payroll & reporting</small></div><strong>→</strong></div></div><div className="gcl-spotlight-floating">✦ <span>Connected from start to finish</span></div></div></div></section>
      <section id="how-it-works" className="gcl-section gcl-process"><div className="gcl-container"><div className="gcl-section-heading"><div><span className="gcl-section-label">HOW IT WORKS / 04</span><h2>From planning to reporting.<br/><em>One continuous workflow.</em></h2></div><p>Bring consistency to the entire operational lifecycle with a shared system for your teams.</p></div><div className="gcl-process-grid">{workflow.map(item => <div className="gcl-process-step" key={item.step}><span className="gcl-process-number">{item.step}</span><h3>{item.title}</h3><p>{item.description}</p><span className="gcl-process-arrow">↗</span></div>)}</div></div></section>
      <section id="solutions" className="gcl-section gcl-audiences"><div className="gcl-container"><div className="gcl-section-heading"><div><span className="gcl-section-label">BUILT FOR YOUR TEAM / 05</span><h2>One system.<br/><em>Every role in sync.</em></h2></div><p>Different responsibilities, one connected operation. Help every team work with the right information.</p></div><div className="gcl-audience-grid">{audiences.map(item => <article className="gcl-audience-card" key={item.title}><span>{item.icon}</span><h3>{item.title}</h3><p>{item.text}</p></article>)}</div></div></section>
      <section className="gcl-statement"><div className="gcl-container"><span>THE GUARDCOMMAND APPROACH</span><p>Less time switching between systems. <em>More time leading your operation.</em></p><a href="#platform">Explore the capabilities ↗</a></div></section>
      <section id="faq" className="gcl-section gcl-faq-section"><div className="gcl-container gcl-faq-layout"><div><span className="gcl-section-label">GOOD TO KNOW / 06</span><h2>Questions?<br/><em>We've got answers.</em></h2><p>Learn more about what GuardCommand is designed to do.</p></div><div className="gcl-faq-list">{questions.map((item, index) => <div className="gcl-faq-item" key={item.q}><button type="button" onClick={() => setOpenQuestion(openQuestion === index ? null : index)} aria-expanded={openQuestion === index}>{item.q}<span>{openQuestion === index ? '−' : '+'}</span></button>{openQuestion === index && <p>{item.a}</p>}</div>)}</div></div></section>
      <section className="gcl-final-cta"><div className="gcl-container gcl-final-inner"><div><span className="gcl-section-label">THE NEXT STEP</span><h2>Ready to run a more<br/><em>connected operation?</em></h2><p>Explore the platform or sign in to your existing GuardCommand workspace.</p><div className="gcl-hero-actions"><a href="#platform" className="gcl-btn gcl-btn-accent">Explore the platform <span>↗</span></a><Link to="/login" className="gcl-btn gcl-btn-ghost">Sign in <span>→</span></Link></div></div><div className="gcl-cta-emblem">G<span>✦</span></div></div></section>
    </main>
    <footer className="gcl-footer"><div className="gcl-container"><div className="gcl-footer-top"><div><Brand inverse/><p>Clarity for the people behind every security operation.</p></div><div className="gcl-footer-links"><div><strong>Platform</strong><a href="#platform">Capabilities</a><a href="#how-it-works">How it works</a><a href="#solutions">Solutions</a></div><div><strong>Resources</strong><a href="#faq">FAQ</a><Link to="/login">Customer sign in</Link><a href="#top">Back to top ↑</a></div></div></div><div className="gcl-footer-bottom"><span>© {new Date().getFullYear()} GuardCommand. All rights reserved.</span><span>Built for security operations.</span></div></div></footer>
  </div>
}
