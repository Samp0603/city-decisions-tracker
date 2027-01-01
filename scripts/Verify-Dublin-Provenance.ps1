param(
    [string]$DatabaseUrl = $env:CITY_TRACKER_DB_URL,
    [string]$DatabaseUser = $env:CITY_TRACKER_DB_USERNAME,
    [string]$StorageRoot = $env:CITY_TRACKER_STORAGE_DIR,
    [string]$Psql = 'psql'
)
$ErrorActionPreference = 'Stop'
if (-not $DatabaseUrl -or -not $DatabaseUser) {
    throw 'Set CITY_TRACKER_DB_URL and CITY_TRACKER_DB_USERNAME for the database to inspect.'
}
$repoRoot = Split-Path $PSScriptRoot -Parent
if (-not $StorageRoot) { $StorageRoot = Join-Path $repoRoot 'backend/storage' }
$storagePath = [IO.Path]::GetFullPath($StorageRoot).TrimEnd([IO.Path]::DirectorySeparatorChar)
$storagePrefix = $storagePath + [IO.Path]::DirectorySeparatorChar
$database = [uri]($DatabaseUrl -replace '^jdbc:', '')
$port = if ($database.Port -gt 0) { $database.Port } else { 5432 }
$previousPassword = $env:PGPASSWORD
try {
    if ($env:CITY_TRACKER_DB_PASSWORD) { $env:PGPASSWORD = $env:CITY_TRACKER_DB_PASSWORD }
    $sql = @'
SELECT coalesce(json_agg(row_to_json(t)),'[]'::json) FROM (
 SELECT d.id,m.stable_source_id,d.document_type,d.official_url,
 pc.sha256,pc.byte_size,pc.storage_key,pc.storage_state,pc.extraction_state,
 count(p.page_number) AS pages,
 count(p.page_number) FILTER (WHERE p.text IS NOT NULL AND btrim(p.text)<>'') AS nonempty_pages
 FROM documents d JOIN meetings m ON m.id=d.meeting_id
 JOIN pdf_contents pc ON pc.id=d.pdf_content_id
 LEFT JOIN pdf_content_pages p ON p.pdf_content_id=pc.id
 WHERE lower(m.city)='dublin'
 AND m.stable_source_id IN ('DUB-CC-2026-11-17','DUB-CC-2026-12-01')
 GROUP BY d.id,m.stable_source_id,pc.id ORDER BY d.id
) t;
'@
    $raw = & $Psql -h $database.Host -p $port -U $DatabaseUser -d $database.AbsolutePath.TrimStart('/') -X -tA -v ON_ERROR_STOP=1 -c $sql
    if ($LASTEXITCODE -ne 0) { throw 'Read-only document query failed.' }
} finally {
    $env:PGPASSWORD = $previousPassword
}
$parsedRecords = ($raw -join '') | ConvertFrom-Json
$records = @($parsedRecords)
$manifest = Get-Content (Join-Path $repoRoot 'dublin-fixtures/dublin-fixtures.json') -Raw | ConvertFrom-Json
$results = @()
foreach ($record in $records) {
    $meeting = $manifest.meetings | Where-Object stableSourceId -eq $record.stable_source_id
    $fixture = $meeting.documents | Where-Object {
        $_.documentType -eq $record.document_type -and $_.officialUrl -ceq $record.official_url
    }
    $status = 'REVIEW'
    $detail = 'Association is not one of the verified fixtures; inspect its official source.'
    if ($fixture) {
        $file = [IO.Path]::GetFullPath((Join-Path $storagePath $record.storage_key))
        if (-not $file.StartsWith($storagePrefix,[StringComparison]::OrdinalIgnoreCase)) {
            throw 'Storage key escapes the configured storage root.'
        }
        $detail = 'Physical PDF missing or metadata/page verification failed.'
        if (Test-Path -LiteralPath $file -PathType Leaf) {
            $hash = (Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash.ToLowerInvariant()
            $size = (Get-Item -LiteralPath $file).Length
            if ($hash -eq $record.sha256 -and $size -eq $record.byte_size -and
                $hash -eq $fixture.fileHash -and $size -eq $fixture.fileSizeBytes -and
                $record.pages -eq $fixture.pageCount -and $record.nonempty_pages -eq $record.pages -and
                $record.storage_state -eq 'available' -and $record.extraction_state -eq 'extracted') {
                $status = 'PASS'
                $detail = 'Official fixture hash, bytes, physical file and all page text verified.'
            }
        }
    }
    $results += [pscustomobject]@{documentId=$record.id;type=$record.document_type;pages=$record.pages;result=$status;detail=$detail}
}
foreach ($meeting in $manifest.meetings) {
    foreach ($fixture in $meeting.documents) {
        if (-not ($records | Where-Object {
            $_.stable_source_id -eq $meeting.stableSourceId -and
            $_.document_type -eq $fixture.documentType -and $_.official_url -ceq $fixture.officialUrl
        })) {
            $results += [pscustomobject]@{documentId='missing';type=$fixture.documentType;pages=0;result='REVIEW';detail='Expected fixture association is missing.'}
        }
    }
}
$results | Format-Table -AutoSize -Wrap
Write-Host 'Read-only audit: no records or physical PDFs were changed. Different source versions require review, not automatic replacement.'
if ($results | Where-Object result -ne 'PASS') { throw 'Provenance review required. Preserve the files and inspect the listed associations with their owner.' }
