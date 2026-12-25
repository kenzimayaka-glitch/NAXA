#!/usr/bin/env bash
set -euo pipefail
[[ "$GITHUB_REPOSITORY" == 'kenzimayaka-glitch/NAXA' && "$GITHUB_ACTIONS" == true ]]
umask 077
# New, unlinked workdir. No project SQL, seeds or migrations.
mkdir "$RUNNER_TEMP/identity"
cd "$RUNNER_TEMP/identity"
supabase init
sed -i 's/^major_version = .*/major_version = 17/' supabase/config.toml
supabase start -x studio,imgproxy,inbucket,logflare,vector,supavisor > "$RUNNER_TEMP/identity.log" 2>&1 || { echo 'Auth startup failed'; exit 1; }
supabase status -o env > "$RUNNER_TEMP/identity.env" 2>/dev/null
