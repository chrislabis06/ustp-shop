import Link from 'next/link'
import type { ReactNode } from 'react'

type DocumentKind = 'terms' | 'privacy'

const documents: Record<DocumentKind, { title: string; updated: string; sections: Array<{ heading: string; body: ReactNode }> }> = {
  terms: {
    title: 'Terms of Service',
    updated: 'Draft for administrator and legal counsel review',
    sections: [
      { heading: '1. About Tatak.Swap', body: <p>Tatak.Swap is a marketplace intended for members of the University of Science and Technology of Southern Philippines (USTP) community to discover and exchange second-hand campus goods. These draft terms describe the rules for using the application and are not yet an approved university policy.</p> },
      { heading: '2. Accounts and eligibility', body: <p>Provide accurate account information, keep your sign-in credentials private, and use only an account you are authorized to control. Registration does not by itself verify student status unless the service explicitly completes that check. You are responsible for activity carried out through your account and should promptly report suspected unauthorized access.</p> },
      { heading: '3. Listings and acceptable use', body: <p>List only items you own or are authorized to sell. Descriptions, condition, price in Philippine pesos, photos, and availability must be accurate and lawful. Do not post counterfeit or stolen goods, weapons, illegal drugs, alcohol or tobacco where prohibited, dangerous or recalled products, academic cheating materials, animals, personal data, or any item prohibited by Philippine law or campus rules. Do not post misleading, discriminatory, harassing, fraudulent, or unsafe content; spam; impersonate another person; or attempt to bypass platform security.</p> },
      { heading: '4. Transactions and meetups', body: <p>Buyers and sellers are responsible for checking an item, agreeing on price and pickup arrangements, and completing their transaction safely. Tatak.Swap does not take possession of goods, process payment, guarantee a listing, or act as a party to a buyer-seller transaction. Arrange exchanges in a public, appropriate campus location, follow USTP rules, and do not share more personal information than needed.</p> },
      { heading: '5. Messages, reports, and moderation', body: <p>Use messaging only to discuss legitimate listings and transactions. Do not use it for threats, harassment, scams, or unsolicited promotions. Administrators may review reports and take reasonable action, including removing content, restricting features, or suspending an account, especially for safety, legal compliance, or repeated rule violations. Where practicable, users will be given a reason and a way to contact support.</p> },
      { heading: '6. Availability and disclaimers', body: <p>The service is provided as available. Listings and user statements are supplied by users and are not endorsements by Tatak.Swap or USTP. To the extent allowed by law, the platform disclaims warranties about uninterrupted availability, listing accuracy, item quality, user identity, and transaction outcomes. Nothing in these terms removes rights that cannot legally be waived.</p> },
      { heading: '7. Changes and contact', body: <p>These draft terms may change after review by USTP administrators or legal counsel. Material changes should be published with an updated date and, where appropriate, communicated to users. Questions or reports may be sent to <a href="mailto:tatak.swap@gmail.com" className="font-semibold text-[#172A4D] underline decoration-[#FFB444] underline-offset-4">tatak.swap@gmail.com</a>.</p> },
    ],
  },
  privacy: {
    title: 'Privacy Policy',
    updated: 'Draft for administrator and legal counsel review',
    sections: [
      { heading: '1. Who is responsible', body: <p>This draft describes how Tatak.Swap handles information for its USTP campus marketplace. The responsible operator/contact details and the applicable USTP privacy office contact must be confirmed by the administrators before publication. The policy is intended to align with the Philippine Data Privacy Act of 2012 (Republic Act No. 10173) and its implementing rules; it is not legal advice.</p> },
      { heading: '2. Information collected', body: <p>Depending on the features you use, the application processes your name and email address for account registration and authentication; profile information; listing titles, descriptions, prices, categories, location/pickup details and photos; favorites; and messages sent in marketplace conversations. If you contact support, it also collects the sender name and email, category, subject, and message. Safety reports include the reporting account, reported listing or user, reason, optional details, and triage status; blocking stores the blocking and blocked account IDs. The service provider and hosting configuration may also process technical information needed to deliver authentication, database, image-storage, and network services. Do not include sensitive personal information in public listings or messages unless necessary.</p> },
      { heading: '3. Purposes and service providers', body: <p>Information is used to create and secure accounts, display and manage listings, save favorites, connect buyers and sellers through messaging, receive and triage support inquiries and safety reports, apply user blocks, enforce marketplace rules, and maintain the service. The application is configured to use Supabase services for authentication and marketplace data; the exact production project, storage setup, access policies, and retention configuration must be confirmed by the operator. Supabase and infrastructure providers may process information on the operator’s behalf under their service terms.</p> },
      { heading: '4. Sharing, visibility, and retention', body: <p>Information in a listing is shown to marketplace users as needed to support the listing. Profile details and messages are available to the people and administrators who need them to operate, support, or moderate the service, subject to configured access controls. Information is not described here as being sold. Data is retained only as long as needed for the stated purposes, account operation, safety, dispute handling, or legal obligations. Exact retention periods, backup deletion cycles, and any cross-border processing must be confirmed and published by the administrators.</p> },
      { heading: '5. Your rights under RA 10173', body: <p>Subject to the law and applicable exceptions, you may ask to be informed about processing, access your personal data, correct inaccurate or incomplete data, and request blocking, erasure, or deletion when appropriate. You may also raise concerns with the service’s privacy contact and, where applicable, the National Privacy Commission. Requests may require reasonable identity verification to protect your account.</p> },
      { heading: '6. Account and data deletion instructions', body: <ol className="list-decimal space-y-2 pl-6"><li>Email <a href="mailto:tatak.swap@gmail.com?subject=Account%20and%20data%20deletion%20request" className="font-semibold text-[#172A4D] underline decoration-[#FFB444] underline-offset-4">tatak.swap@gmail.com</a> from the email address registered to your account. Use the subject “Account and data deletion request”.</li><li>Include your account email, display name, and whether you want account closure, deletion of associated data, or both. Do not send your password or verification codes.</li><li>Administrators will acknowledge the request, verify that you control the account, and explain if any information must be retained by law or for a documented safety/dispute purpose.</li><li>The intended service target is to acknowledge within five business days and complete or provide a status update within 30 calendar days. If identity checks, legal obligations, backups, or technical dependencies require more time, the operator should explain the reason and expected next update. These targets require administrator approval before they are treated as service commitments.</li></ol> },
      { heading: '7. Security, children, and policy updates', body: <p>Reasonable safeguards should be maintained for account and marketplace information, with access limited to authorized purposes. No online service can promise absolute security. The marketplace is intended for the USTP community; administrators should confirm age and consent requirements before allowing minors to register. This draft may be updated after review, with the effective date and material changes stated in the published version.</p> },
    ],
  },
}

export function LegalDocument({ kind, onBack }: { kind: DocumentKind; onBack?: () => void }) {
  const document = documents[kind]
  return (
    <article className="mx-auto w-full max-w-4xl rounded-3xl border border-[#D9E0EA] bg-white p-6 shadow-sm sm:p-10 lg:p-14">
      <div className="mb-8 flex flex-wrap items-center justify-between gap-4">
        {onBack ? <button type="button" onClick={onBack} className="rounded-full border border-[#D9E0EA] px-4 py-2 text-sm font-semibold text-[#172A4D] transition hover:bg-[#F5F7FA]">← Back to sign up</button> : <Link href="/" className="rounded-full border border-[#D9E0EA] px-4 py-2 text-sm font-semibold text-[#172A4D] transition hover:bg-[#F5F7FA]">← Back to home</Link>}
        <span className="text-xs font-semibold uppercase tracking-[0.12em] text-[#69758A]">{document.updated}</span>
      </div>
      <h1 className="text-3xl font-extrabold tracking-tight text-[#172A4D] sm:text-4xl">{document.title}</h1>
      <div role="note" className="mt-6 rounded-2xl border border-[#F0CB8B] bg-[#FFF8EB] p-4 text-sm leading-6 text-[#59451F]">
        <strong>Draft notice:</strong> This is a standard draft for discussion and must be reviewed and approved by USTP administrators or qualified Philippine legal counsel before it is relied on as the official policy. Contact and processing commitments below require confirmation.
      </div>
      <div className="mt-8 space-y-8 text-[15px] leading-7 text-[#465269]">
        {document.sections.map((section) => <section key={section.heading}><h2 className="mb-2 text-lg font-bold text-[#172A4D]">{section.heading}</h2>{section.body}</section>)}
      </div>
    </article>
  )
}

export function LegalPage({ kind }: { kind: DocumentKind }) {
  return <main className="min-h-screen bg-[#F5F7FA] px-4 py-8 sm:px-8 sm:py-12"><LegalDocument kind={kind} /></main>
}
