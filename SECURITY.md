# Security

Nijatva Notes holds notes that may be private, and its vault claims to protect them. If you
think either claim is wrong, say so.

## Reporting

Write to **Vasudev.work@rediffmail.com** with `Nijatva Notes security` in the subject.

Please do not open a public issue for a vulnerability, and do not test against anyone else's
device or data.

## What to expect

- An acknowledgement within 72 hours.
- An assessment and a rough timeline within a week.
- Credit in the release notes if you want it, and a fix before public disclosure where the
  fix is in reach.

There is no bug bounty. This is one developer, not a company.

## In scope

- The vault: key derivation, encryption, when the key is held in memory, auto-lock.
- File handling: where notes are written, what export writes, what the manifest allows.
- Anything that could make the app reach the network, since it declares no `INTERNET`
  permission.

## Out of scope

- A device that is rooted or already compromised while unlocked.
- The lack of a passphrase recovery — that is the design, and the app says so before you set
  one.
- Debug builds signed with a shared debug key.
