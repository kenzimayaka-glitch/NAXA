// The register cannot declare an approval optional by omitting its key.
export const requiredReviews = Object.freeze([
  "legal-identity-and-texts",
  "fulfulde-and-english-review",
  "art-direction-review",
  "support-and-demo-qualification",
  "manual-accessibility-and-performance",
  "cloudflare-preview-and-rollback",
  "explicit-production-approval",
  "arabic-translation-review"
]);
export function publicationBlockers(status, media, releases, products) {
  const approvals = status?.approvals;
  const ids = new Set([...requiredReviews, ...Object.keys(approvals ?? {})]);
  const errors = [...ids].filter(id => {
    if (!approvals || !Object.hasOwn(approvals,id)) return true;
    const review=approvals[id];
    if (!review || !Object.hasOwn(review,'reference') || (Object.hasOwn(review,'approved') && review.approved !== true) ||
        (Object.hasOwn(review,'status') && review.status !== 'approved')) return true;
    const ref = review.reference;
    return typeof ref !== 'string' || !ref.trim();
  });
  if (!Array.isArray(media?.assets) || !media.assets.length ||
      media.assets.some(a => a?.rights !== 'existing-commercial-approved')) errors.push('media-rights');
  if (!products.length || products.length !== releases.size ||
      new Set(products.map(p => p.slug)).size !== products.length ||
      products.some(p => !releases.has(p.slug))) errors.push('product-release-coverage');
  return errors;
}
