# Agricultural Advisory Evidence and Biosecurity Policy
## Pomegranate Crop Disease Detection and Intelligent Advisory System (Phase 6)

---

### 1. Ethical, Agronomic, and Legal Motivation

Automated computer vision systems operating in agriculture must adhere to strict safety, scientific, and regulatory standards. Injudicious pesticide spraying can cause:
1. **Pesticide Resistance:** Indiscriminate fungicide application breeds resistant strains of *Colletotrichum gloeosporioides* or *Xanthomonas*.
2. **Fruit Residue Violations:** Export-grade pomegranate (*Bhagwa* variety) destined for European and Middle Eastern markets faces stringent Maximum Residue Limits (MRL). Unapproved sprays lead to export rejection and heavy financial loss.
3. **Phytotoxicity & Economic Harm:** Incorrect chemical combinations cause leaf scorch, fruit rind russeting, and unnecessary expenditure for smallholder farmers.

To eliminate these hazards, this project enforces an evidence-based **Bilingual Agricultural Advisory Policy**.

---

### 2. Evidence Rules & Guidelines

1. **Authoritative Sourcing:**<br>
   All advisory content must be sourced directly from accredited national research institutes and state agricultural universities, prioritizing:
   - **Primary Authority:** ICAR - National Research Centre on Pomegranate (NRCP), Kegaon, Solapur, Maharashtra (`https://nrcpomegranate.icar.gov.in`).
   - **Secondary Authority:** Mahatma Phule Krishi Vidyapeeth (MPKV), Rahuri, Maharashtra.
2. **Citation Traceability:**<br>
   Every entry in the advisory catalog must record:
   - Specific publication or advisory title.
   - Sponsoring institution and authoring department.
   - Canonical URL or digital archive link.
   - Publication date and last review date.
3. **Chemical Prescription Prohibition:**<br>
   The automated AI microservice **never prescribes specific chemical dosages, spray intervals, or tank mixes** as an autonomous directive.
   - When commercial crop protection products are cited in educational literature, they are described as general historical guidance, accompanied by the mandatory directive: *"Consult your local Agricultural Extension Officer or Krishi Vigyan Kendra before purchasing or applying any chemical pesticide."*
4. **Cultural and Preventive Priority:**<br>
   Guidance prioritizes:
   - Certified pathogen-free tissue-cultured planting material.
   - Sanitation and disposal of mummified fruits and blighted twigs.
   - Tree spacing (4.5m x 3.0m) and pruning for aeration and sunlight.
   - Tool sterilization (2.5% sodium hypochlorite) during pruning operations.
   - Proper Bahar management (Ambe, Mrig, or Hasta).
5. **Separate Multilingual Review:**<br>
   English (`en`) and Marathi (`mr`) fields are maintained as independent human-reviewed records. Machine-translated agricultural terms (e.g., mistranslating "Bacterial Blight" as something other than "तेल्या") are strictly avoided.
6. **Mandatory Disclaimer:**<br>
   Every advisory payload returned by the API embeds the prominent disclaimer that computer vision recommendations are supportive and do not replace field pathology inspection.

---

### 3. Advisory Status Lifecycle

```text
+---------------------------------------------------------------------------------+
|                       ADVISORY ENTRY STATUS TAXONOMY                            |
+---------------------------------------------------------------------------------+
|                                                                                 |
|  [ VERIFIED ]       Meets all evidence criteria: grounded in published         |
|                     ICAR-NRCP literature, reviewed by plant pathologist,        |
|                     includes both English and Marathi reviewed text.           |
|                                                                                 |
|  [ PENDING_REVIEW ] Drafted entry from academic literature awaiting field       |
|                     extension verification or localized translation audit.      |
|                                                                                 |
|  [ UNAVAILABLE ]    No verified literature exists for the queried pathogen,     |
|                     or model classification was flagged as uncertain.           |
|                     Returns safe fallback advising expert consultation.         |
+---------------------------------------------------------------------------------+
```

Only entries marked `verified` may be served as actionable management advice. All other queries return conservative educational fallback text.
