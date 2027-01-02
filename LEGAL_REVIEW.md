# Legal Review Follow-Ups

These follow-ups are unresolved until the responsible notary records approval
for the matching template catalog version in
`legal-release-approvals.json`. The release preflight enforces that record; see
`../docs/LEGAL_RELEASE_GATE.md` for the required evidence and renewal rules.

The vehicle-sale document text was carried forward from the original
implementation. The modernization intentionally does not reinterpret legal
language.

The mutual-agreement workflow was derived from two supplied private mutual
agreements with notarial authentication. Their spelling and grammar were
normalized during implementation, but the resulting clauses still require
review by the responsible Salvadoran notary before production use.

Items requiring legal or product-owner confirmation before wording changes:

- Confirm spelling, accents, punctuation, and grammatical agreement in the
  existing contract and authentication clauses.
- Confirm whether the sale price must be entered as words, numbers, or both.
  The current generator inserts the value supplied by the form.
- Confirm the placement of `EN CALIDAD DE` immediately after `DOMINIO` in
  both the vehicle-sale contract and its authentication.
- Confirm when `institucion` is required for `calidad_de` values such as
  `Prenda`. It remains optional because the original form did not capture it.
- Confirm whether DUI and NIT terminology or formats need adjustment for
  current Salvadoran identification practices.

- Confirm the wording “y temporalmente en el departamento de …” when the
  notary's recorded department differs from the place of execution. Review the
  vehicle-sale authentication, both mutual-agreement instruments, and the
  premarital act and civil marriage deed independently.

Review the territorial wording in vehicle sales, mutual agreements, and
marriages. Confirm the district formula in appearances, the wording for the
place of the act, and the treatment of foreign domiciles. Digital and printed
outputs should distinguish the place of execution from a party's domicile.

Mutual-agreement items requiring confirmation:

- Confirm the proposed opening by guarantee type, including the book and
  instrument numbers in words. The local reference set includes two openings
  with an instrument number. The order and punctuation for the added book
  follow the example supplied for this change and remain subject to review.
- Confirm the public-deed closing and the omission of the printed signature
  table. The closing still records the act of signing.
- Consult [Ley de Notariado, artículo 32](https://www.asamblea.gob.sv/sites/default/files/documents/decretos/36BE522E-4CA9-4BD6-B8C5-4E2E85044278.pdf#page=7)
  and [El Libro de Protocolo](https://www.csj.gob.sv/wp-content/uploads/2021/10/07-14.10.2021-El-Libro-de-Protocolo.doc7_.pdf#page=1)
  for the protocol context.

- Confirm the final wording of the funds, maturity, default, jurisdiction,
  tax, anti-money-laundering, and anti-usury clauses.
- Confirm whether the private agreement must always be reproduced literally
  inside the authentication act.
- Confirm whether bank and account are always mandatory or whether cash and
  other payment methods must be supported.
- Confirm wording for one payment versus installments, including whether each
  installment includes capital and interest.
- Confirm when interest, default interest, a bill of exchange, its due date,
  and administrative expenses are permitted or required.
- Confirm whether the creditor must expressly accept the debtor's special
  domicile and how the number of useful pages must be stated.


## Documentación de iglesias

El catálogo `church` v1 se preparó con tres expedientes de constitución, tres
expedientes de certificación de 2025–2026 y modelos del Registro. Se conserva
la evidencia con datos personales fuera del repositorio.

- Constitución. Revisar la solicitud, el contenido del acta y las firmas que
  constan en el original. Confirmar las cláusulas de representación,
  admisión, quórum, reforma, disolución y remisión de la nómina antes de
  aprobar los estatutos base. Revisar la copia independiente y el artículo
  que remite a la integración de la junta.
  [Instructivo de constitución](https://www.gobernacion.gob.sv/wp-content/uploads/download-manager-files/Instructivo%20de%20Constituci%C3%B3n%20PJCA%20Iglesia%202022.pdf)
- Certificación de junta. Revisar la autoridad de la persona certificante, el
  punto de acta, la convocatoria, las reglas de elección, las fechas del
  período y el texto para asambleas virtuales. Confirmar la presentación en
  original y copia, el orden de los anexos y la impresión frente y vuelto.
  [Instructivo de juntas directivas](https://www.gobernacion.gob.sv/wp-content/uploads/download-manager-files/Instructivo%20para%20Certificaci%C3%B3n%20de%20Juntas%20Directivas%20Iglesias%202022.pdf)
- Nómina y auténticas. Revisar el caso de nómina presentada por separado, los
  documentos de identificación aplicables, los avisos de terceros y las
  variantes de presentación personal, firma puesta y firma reconocida.
  Verificar el lugar y fecha de cada emisión y su auténtica, y comparar Word
  y PDF con nóminas de varias páginas.
  [Instructivo de nómina](https://www.gobernacion.gob.sv/wp-content/uploads/download-manager-files/Instructivo%20para%20Certificaci%C3%B3n%20de%20N%C3%B3mina%20de%20Miembros%20Iglesias%202022.pdf)
