"""Privacy-preserving shape/correlation check for already verified QA attestations.
This is not a provider connector and does not authenticate any evidence.
Only an authorized provider verifier can attest the upstream events.
"""
from datetime import datetime, timezone
from uuid import UUID

def operator_evidence_status(intent, debit, credit, *, source_verified=False):
    # The verifier result is supplied out of band, never read from the payload.
    if source_verified is not True:
        return "waiting_for_verified_operator"
    try:
        if intent["provider"] not in ("orange_money", "mtn_momo"):
            return "mismatch"
        if any(type(x["amount"]) is not int or x["amount"] <= 0
               or x["currency"] != "XAF" for x in (intent, debit, credit)):
            return "mismatch"
        for key in ("provider", "intent_id", "merchant_id", "amount"):
            if any(x[key] != intent[key] for x in (debit, credit)):
                return "mismatch"
        for key in ("intent_id", "merchant_id"):
            UUID(intent[key])
        if not (UUID(debit["transfer_id"]) == UUID(credit["transfer_id"])
                and UUID(debit["event_id"]) != UUID(credit["event_id"])):
            return "mismatch"
        if ((debit["kind"], credit["kind"]) != ("payer_debit", "merchant_credit")
                or any(x["state"] != "confirmed" for x in (debit, credit))):
            return "waiting_for_confirmed_pair"
        dates = [datetime.fromisoformat(x) for x in
                 (intent["opened_at"], debit["occurred_at"],
                  credit["occurred_at"], intent["expires_at"])]
        if any(x.utcoffset() is None for x in dates) or dates != sorted(dates):
            return "mismatch"
        return "verified_pair_for_qa_review"  # Never create a receipt or a payment.
    except (KeyError, TypeError, AttributeError, ValueError, OverflowError):
        return "mismatch"
