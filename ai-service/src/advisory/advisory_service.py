"""
advisory_service.py
-------------------
Phase 6 Data-Driven Bilingual Agricultural Advisory Engine.

Adheres strictly to the scientific evidence policy:
- Grounded in official publications from ICAR - National Research Centre on Pomegranate, Solapur.
- Distinctly stores and serves English ('en') and Marathi ('mr') reviewed agronomic advice.
- Enforces explicit verification status: 'verified', 'pending_review', 'unavailable'.
- Never invents chemical doses or prescriptions; prioritizes cultural sanitation and expert escalation.
"""

import json
from pathlib import Path
from dataclasses import dataclass, field
from typing import Dict, Any, List, Optional


SUPPORTED_LANGUAGES = ["en", "mr"]
DEFAULT_LANGUAGE = "en"

DISCLAIMER_TEXT = {
    "en": (
        "DISCLAIMER: This agricultural guidance is grounded in published literature from "
        "ICAR - National Research Centre on Pomegranate (Solapur). It provides preventive "
        "cultural and orchard management recommendations and does NOT substitute for an in-person "
        "inspection by an accredited agricultural officer. Never apply chemical fungicides "
        "without local agronomist confirmation."
    ),
    "mr": (
        "सूचना: ही कृषी सल्लागार माहिती भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र (सोलापूर) "
        "च्या प्रकाशित मार्गदर्शनावर आधारित आहे. यामध्ये प्रतिबंधात्मक व मशागतीचे उपाय सुचवले आहेत. "
        "ही माहिती प्रत्यक्ष शेत पाहणी करणाऱ्या कृषी अधिकाऱ्यांच्या सल्ल्याला पर्याय ठरू शकत नाही. "
        "स्थानिक कृषी तज्ज्ञांच्या सल्ल्याशिवाय कोणतेही रासायनिक बुरशीनाशक वापरू नये."
    )
}

FALLBACK_ADVISORY = {
    "en": {
        "disease_id": "unknown_or_unverified",
        "common_name": "Unverified Crop Condition",
        "causal_organism": "Undetermined",
        "symptoms": "Atypical or unverified foliar/fruit symptom profile.",
        "preventive_measures": "Isolate affected plant tissue. Avoid handling infected parts before healthy trees.",
        "cultural_practices": "Prune visibly decaying matter and burn outside the orchard. Maintain orchard hygiene.",
        "monitoring_guidance": "Monitor daily for spot expansion or water-soaked margins.",
        "when_to_consult_expert": "Consult your local District Agriculture Extension Officer or KVK plant pathologist immediately.",
        "source": {
            "title": "General Pomegranate Health Advisory",
            "organization": "ICAR - National Research Centre on Pomegranate, Solapur",
            "url": "https://nrcpomegranate.icar.gov.in"
        },
        "review_status": "unavailable",
        "last_reviewed_date": "2026-06-15"
    },
    "mr": {
        "disease_id": "unknown_or_unverified",
        "common_name": "अपुष्ट पीक स्थिती",
        "causal_organism": "अनिर्धारित",
        "symptoms": "असामान्य किंवा अप्रमाणित लक्षणे.",
        "preventive_measures": "रोगट झाडे वेगळी ठेवा. निरोगी झाडांना हात लावण्यापूर्वी हात व अवजारे स्वच्छ करा.",
        "cultural_practices": "सुकलेल्या व रोगट फांद्या तोडून बागेबाहेर जाळून टाका. बाग स्वच्छ ठेवा.",
        "monitoring_guidance": "ठिपक्यांचा फैलाव होतो का यावर दररोज लक्ष ठेवा.",
        "when_to_consult_expert": "त्वरित आपल्या स्थानिक तालुका कृषी अधिकारी किंवा कृषी विज्ञान केंद्राशी संपर्क साधा.",
        "source": {
            "title": "सर्वसाधारण डाळिंब आरोग्य सल्ला",
            "organization": "भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र, सोलापूर",
            "url": "https://nrcpomegranate.icar.gov.in"
        },
        "review_status": "unavailable",
        "last_reviewed_date": "2026-06-15"
    }
}


@dataclass
class AdvisoryEntry:
    disease_id: str
    language: str
    common_name: str
    causal_organism: str
    symptoms: str
    conditions_favoring: Optional[str]
    preventive_measures: str
    cultural_practices: str
    monitoring_guidance: str
    when_to_consult_expert: str
    source: Dict[str, Any]
    review_status: str  # 'verified', 'pending_review', 'unavailable'
    last_reviewed_date: str
    disclaimer: str

    def to_dict(self) -> Dict[str, Any]:
        return {
            "disease_id": self.disease_id,
            "language": self.language,
            "common_name": self.common_name,
            "causal_organism": self.causal_organism,
            "symptoms": self.symptoms,
            "conditions_favoring": self.conditions_favoring,
            "preventive_measures": self.preventive_measures,
            "cultural_practices": self.cultural_practices,
            "monitoring_guidance": self.monitoring_guidance,
            "when_to_consult_expert": self.when_to_consult_expert,
            "source": self.source,
            "review_status": self.review_status,
            "last_reviewed_date": self.last_reviewed_date,
            "disclaimer": self.disclaimer
        }


class AdvisoryService:
    """Service for retrieving validated, bilingual ICAR-NRCP agricultural advisory."""

    def __init__(self, data_dir: Optional[Path] = None):
        if data_dir is None:
            self.data_dir = Path(__file__).resolve().parent.parent.parent / "data" / "advisory"
        else:
            self.data_dir = Path(data_dir).resolve()

        self._catalog: Dict[str, Dict[str, Any]] = {}
        self._aliases: Dict[str, str] = {}
        self._index: Dict[str, Any] = {}
        self._load_catalog()

    def _load_catalog(self):
        if not self.data_dir.exists():
            return

        index_file = self.data_dir / "catalog_index.json"
        if index_file.exists():
            with open(index_file, 'r', encoding='utf-8') as f:
                self._index = json.load(f)

        for json_file in self.data_dir.glob("*.json"):
            if json_file.name == "catalog_index.json":
                continue
            try:
                with open(json_file, 'r', encoding='utf-8') as f:
                    entry = json.load(f)
                    d_id = entry.get("disease_id")
                    if d_id:
                        self._catalog[d_id] = entry
                        self._aliases[d_id.lower()] = d_id
                        for alias in entry.get("aliases", []):
                            self._aliases[alias.lower()] = d_id
            except Exception as e:
                print(f"[WARN] Failed to load advisory file {json_file}: {e}")

    def list_supported_classes(self) -> List[Dict[str, Any]]:
        """Returns catalog index list of diseases and review statuses."""
        if self._index and "disease_classes" in self._index:
            return self._index["disease_classes"]

        return [
            {
                "disease_id": d_id,
                "canonical_name": entry.get("common_name", {}).get("en", d_id),
                "review_status": entry.get("review_status", "unavailable")
            }
            for d_id, entry in self._catalog.items()
        ]

    def get_supported_languages(self) -> List[str]:
        return SUPPORTED_LANGUAGES.copy()

    def resolve_disease_id(self, raw_name: str) -> Optional[str]:
        """Maps aliases (e.g. 'cercospora_leaf_spot' or 'telya') to canonical disease ID."""
        clean = raw_name.strip().lower()
        return self._aliases.get(clean)

    def get_advisory(
        self,
        disease_name: str,
        lang: str = "en"
    ) -> AdvisoryEntry:
        """
        Retrieves bilingual advisory for a given disease class and language.

        Args:
            disease_name: Class name or alias (e.g. 'bacterial_blight', 'cercospora', 'healthy').
            lang: Target language code ('en' or 'mr').

        Returns:
            AdvisoryEntry object with full attribution and disclaimer.
        """
        target_lang = lang.lower() if lang else DEFAULT_LANGUAGE
        if target_lang not in SUPPORTED_LANGUAGES:
            target_lang = DEFAULT_LANGUAGE

        canonical_id = self.resolve_disease_id(disease_name)
        if not canonical_id or canonical_id not in self._catalog:
            # Return general fallback advisory
            fb = FALLBACK_ADVISORY.get(target_lang, FALLBACK_ADVISORY["en"])
            return AdvisoryEntry(
                disease_id=disease_name,
                language=target_lang,
                common_name=fb["common_name"],
                causal_organism=fb["causal_organism"],
                symptoms=fb["symptoms"],
                conditions_favoring=None,
                preventive_measures=fb["preventive_measures"],
                cultural_practices=fb["cultural_practices"],
                monitoring_guidance=fb["monitoring_guidance"],
                when_to_consult_expert=fb["when_to_consult_expert"],
                source=fb["source"],
                review_status="unavailable",
                last_reviewed_date=fb["last_reviewed_date"],
                disclaimer=DISCLAIMER_TEXT.get(target_lang, DISCLAIMER_TEXT["en"])
            )

        raw = self._catalog[canonical_id]
        review_status = raw.get("review_status", "pending_review")

        # Extract localized fields
        def get_loc(field_name: str) -> str:
            val = raw.get(field_name, {})
            if isinstance(val, dict):
                return val.get(target_lang, val.get("en", ""))
            return str(val)

        return AdvisoryEntry(
            disease_id=canonical_id,
            language=target_lang,
            common_name=get_loc("common_name"),
            causal_organism=raw.get("causal_organism", "N/A"),
            symptoms=get_loc("symptoms"),
            conditions_favoring=get_loc("conditions_favoring"),
            preventive_measures=get_loc("preventive_measures"),
            cultural_practices=get_loc("cultural_practices"),
            monitoring_guidance=get_loc("monitoring_guidance"),
            when_to_consult_expert=get_loc("when_to_consult_expert"),
            source=raw.get("source", {}),
            review_status=review_status,
            last_reviewed_date=raw.get("last_reviewed_date", "2026-06-15"),
            disclaimer=DISCLAIMER_TEXT.get(target_lang, DISCLAIMER_TEXT["en"])
        )
