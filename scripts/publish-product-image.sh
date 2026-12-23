#!/usr/bin/env bash
# Publish an image you have rights to use. Bucket stays private; configure approved CloudFront distribution.
set -euo pipefail
: "${AWS_S3_BUCKET:?Set the existing private S3 bucket name}"
: "${ASSET_BASE_URL:?Set HTTPS CloudFront base URL for that bucket}"
file="${1:?Usage: bash scripts/publish-product-image.sh path/to/photo SKU}"
sku="${2:?Provide catalog SKU}"
[[ "$sku" =~ ^[a-zA-Z0-9_-]{1,60}$ ]] || { echo "Invalid SKU" >&2; exit 1; }
[[ -f "$file" ]] || { echo "Image not found" >&2; exit 1; }
[[ "$ASSET_BASE_URL" =~ ^https://[a-zA-Z0-9.-]+(/[a-zA-Z0-9_/-]*)?$ ]] || { echo "Set a valid HTTPS asset URL" >&2; exit 1; }
[[ "$(wc -c < "$file")" -le 10000000 ]] || { echo "Image is larger than 10 MB" >&2; exit 1; }
mime=$(file --brief --mime-type "$file")
case "$mime" in
  image/jpeg) ext=jpg ;;
  image/png) ext=png ;;
  image/webp) ext=webp ;;
  *) echo "Only JPEG PNG WebP images are accepted" >&2; exit 1 ;;
esac
sha=$(sha256sum "$file" | cut -d' ' -f1)
key="products/$sku/$sha.$ext"
aws s3api put-object --bucket "$AWS_S3_BUCKET" --key "$key" --body "$file" --content-type "$mime" --cache-control 'public,max-age=31536000,immutable' >/dev/null
printf '%s/%s\n' "${ASSET_BASE_URL%/}" "$key"
