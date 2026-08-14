/**
 * TaxEase Tax Document Vault & AI-Assisted Extraction Module.
 */

let currentExtractedDocId = null;
let currentExtractionData = null;

document.addEventListener('DOMContentLoaded', () => {
    loadDocuments();

    const uploadForm = document.getElementById('uploadDocForm');
    if (uploadForm) {
        uploadForm.addEventListener('submit', handleUploadDocument);
    }

    const fyFilter = document.getElementById('docFyFilter');
    if (fyFilter) {
        fyFilter.addEventListener('change', loadDocuments);
    }

    const fileInput = document.getElementById('docFileInput');
    if (fileInput) {
        fileInput.addEventListener('change', validateSelectedFile);
    }
});

function validateSelectedFile() {
    const fileInput = document.getElementById('docFileInput');
    const errorEl = document.getElementById('docFileError');
    if (!fileInput || !fileInput.files || fileInput.files.length === 0) return true;

    const file = fileInput.files[0];
    const allowedTypes = ['application/pdf', 'image/jpeg', 'image/png', 'image/jpg'];
    const maxSizeBytes = 10 * 1024 * 1024; // 10 MB

    if (!allowedTypes.includes(file.type)) {
        if (errorEl) {
            errorEl.textContent = 'Invalid file format. Only PDF, JPG, and PNG documents are supported.';
            errorEl.style.display = 'block';
        }
        fileInput.value = '';
        return false;
    }

    if (file.size > maxSizeBytes) {
        if (errorEl) {
            errorEl.textContent = `File size exceeds 10MB limit (${(file.size / (1024 * 1024)).toFixed(2)} MB). Please upload a smaller file.`;
            errorEl.style.display = 'block';
        }
        fileInput.value = '';
        return false;
    }

    if (errorEl) errorEl.style.display = 'none';
    return true;
}

async function loadDocuments() {
    const fy = document.getElementById('docFyFilter')?.value || '';
    const tbody = document.getElementById('documentsTableBody');
    if (!tbody) return;

    try {
        let endpoint = '/api/v1/documents';
        if (fy) endpoint += `?financialYear=${encodeURIComponent(fy)}`;

        const response = await window.api.get(endpoint);
        if (response && response.data) {
            renderDocumentsTable(response.data);
        }
    } catch (err) {
        console.error('Failed to load documents:', err);
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-danger py-4">Failed to load documents: ${err.message}</td></tr>`;
    }
}

function renderDocumentsTable(docs) {
    const tbody = document.getElementById('documentsTableBody');
    if (!tbody) return;

    tbody.innerHTML = '';
    if (!docs || docs.length === 0) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">No documents found in vault. Click "+ Upload Document" to attach Form 16 or investment proofs.</td></tr>';
        return;
    }

    docs.forEach(doc => {
        const tr = document.createElement('tr');
        const sizeKb = doc.fileSizeBytes ? (doc.fileSizeBytes / 1024).toFixed(0) + ' KB' : '-';
        const uploadDate = doc.uploadedAt ? new Date(doc.uploadedAt).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }) : '-';

        tr.innerHTML = `
            <td>
                <span class="font-bold">${escapeHtml(doc.fileName)}</span>
                <div class="text-muted" style="font-size:0.75rem">${doc.uuid}</div>
            </td>
            <td><span class="badge badge-primary">${escapeHtml(doc.documentCategory || 'OTHER')}</span></td>
            <td>${doc.financialYear || '-'}</td>
            <td>${sizeKb}</td>
            <td><span class="badge ${doc.verified ? 'badge-success' : 'badge-warning'}">${doc.verified ? 'Verified' : 'Pending'}</span></td>
            <td style="font-size:0.8125rem; color:var(--text-subtle);">${uploadDate}</td>
            <td>
                <div style="display: flex; gap: 0.35rem; flex-wrap: wrap;">
                    <button class="btn btn-sm btn-primary" onclick="triggerAIExtraction(${doc.id})" title="AI Scan & Extract" style="font-size: 0.75rem; padding: 0.25rem 0.5rem;">🤖 Scan</button>
                    <button class="btn btn-sm btn-outline" onclick="viewDocumentMetadata(${doc.id})" title="View Details">🔍</button>
                    <button class="btn btn-sm btn-secondary" onclick="downloadDocument(${doc.id}, '${escapeHtml(doc.fileName)}')" title="Download">⬇️</button>
                    <button class="btn btn-sm btn-secondary" onclick="deleteDocument(${doc.id})" title="Delete">🗑️</button>
                </div>
            </td>
        `;
        tbody.appendChild(tr);
    });
}

async function handleUploadDocument(e) {
    e.preventDefault();
    if (!validateSelectedFile()) return;

    const btn = document.getElementById('saveDocBtn');
    if (btn) {
        btn.disabled = true;
        btn.innerHTML = 'Uploading Proof...';
    }

    try {
        const fileInput = document.getElementById('docFileInput');
        const file = fileInput?.files?.[0];
        const category = document.getElementById('docCategory')?.value || 'FORM_16';
        const fy = document.getElementById('docFinancialYear')?.value || '2024-25';

        const payload = {
            fileName: file ? file.name : 'Tax_Proof.pdf',
            documentCategory: category,
            financialYear: fy,
            fileSizeBytes: file ? file.size : 1024 * 350,
            contentType: file ? file.type : 'application/pdf'
        };

        const res = await window.api.post('/api/v1/documents', payload);
        if (res && res.data) {
            window.showToast('Document securely recorded in vault', 'success');
            closeModal('uploadDocModal');
            document.getElementById('uploadDocForm').reset();
            loadDocuments();

            // Prompt optional AI extraction
            if (confirm('Document uploaded! Would you like to run AI Information Extraction to detect income/deduction amounts?')) {
                triggerAIExtraction(res.data.id);
            }
        }
    } catch (err) {
        window.showToast(err.message || 'Failed to upload document', 'danger');
    } finally {
        if (btn) {
            btn.disabled = false;
            btn.innerHTML = 'Upload Document';
        }
    }
}

/* -------------------------------------------------------------------------- */
/* AI Information Extraction & Confirmation Workflow                          */
/* -------------------------------------------------------------------------- */

window.triggerAIExtraction = async function(docId) {
    currentExtractedDocId = docId;
    window.showToast('Scanning document with AI extraction model...', 'info');

    try {
        const res = await window.api.post(`/api/v1/documents/${docId}/extract`, {});
        if (res && res.data) {
            currentExtractionData = res.data;
            displayExtractionConfirmation(res.data);
        }
    } catch (err) {
        window.showToast(err.message || 'AI extraction failed for this document', 'danger');
    }
};

function displayExtractionConfirmation(data) {
    document.getElementById('extDocName').textContent = data.fileName;
    document.getElementById('extDocType').textContent = data.extractedDocumentType || 'Financial Document';
    document.getElementById('extCategory').textContent = data.category || 'General';
    document.getElementById('extRecordType').textContent = data.recordType === 'INCOME' ? 'Income Stream' : 'Deduction / Investment Claim';
    document.getElementById('extAmount').textContent = data.amount ? window.formatINR(data.amount) : 'Not Detected';
    document.getElementById('extFy').textContent = data.financialYear || '2024-25';
    document.getElementById('extIssuer').textContent = data.issuer || 'Not Specified';
    document.getElementById('extConfidence').textContent = `${((data.confidenceScore || 0.85) * 100).toFixed(0)}% Confidence`;

    // Prefill Edit Inputs
    document.getElementById('editExtRecordType').value = data.recordType || 'INCOME';
    document.getElementById('editExtCategory').value = data.category || 'Salary';
    document.getElementById('editExtAmount').value = data.amount || '';
    document.getElementById('editExtFy').value = data.financialYear || '2024-25';
    document.getElementById('editExtIssuer').value = data.issuer || '';

    // Switch to View Mode
    document.getElementById('extractionViewMode').style.display = 'block';
    document.getElementById('extractionEditMode').style.display = 'none';

    openModal('extractionConfirmModal');
}

window.switchToEditExtraction = function() {
    document.getElementById('extractionViewMode').style.display = 'none';
    document.getElementById('extractionEditMode').style.display = 'block';
};

window.cancelEditExtraction = function() {
    document.getElementById('extractionViewMode').style.display = 'block';
    document.getElementById('extractionEditMode').style.display = 'none';
};

window.acceptExtraction = async function() {
    if (!currentExtractedDocId || !currentExtractionData) return;

    try {
        const payload = {
            action: 'ACCEPT',
            recordType: currentExtractionData.recordType || 'INCOME',
            category: currentExtractionData.category || 'Salary',
            amount: currentExtractionData.amount || 0,
            financialYear: currentExtractionData.financialYear || '2024-25',
            sourceOrIssuer: currentExtractionData.issuer || 'AI Document Extraction',
            description: `Imported from ${currentExtractionData.fileName}`
        };

        const res = await window.api.post(`/api/v1/documents/${currentExtractedDocId}/extraction/action`, payload);
        if (res && res.data) {
            window.showToast('Extracted record verified and added to your tax ledger!', 'success');
            closeModal('extractionConfirmModal');
            loadDocuments();
        }
    } catch (err) {
        window.showToast(err.message || 'Failed to accept extraction', 'danger');
    }
};

window.saveEditedExtraction = async function(e) {
    if (e) e.preventDefault();
    if (!currentExtractedDocId) return;

    try {
        const payload = {
            action: 'EDIT',
            recordType: document.getElementById('editExtRecordType').value,
            category: document.getElementById('editExtCategory').value,
            amount: parseFloat(document.getElementById('editExtAmount').value) || 0,
            financialYear: document.getElementById('editExtFy').value,
            sourceOrIssuer: document.getElementById('editExtIssuer').value,
            description: `Imported from ${currentExtractionData?.fileName || 'Document'}`
        };

        const res = await window.api.post(`/api/v1/documents/${currentExtractedDocId}/extraction/action`, payload);
        if (res && res.data) {
            window.showToast('Modified record saved to your tax ledger!', 'success');
            closeModal('extractionConfirmModal');
            loadDocuments();
        }
    } catch (err) {
        window.showToast(err.message || 'Failed to save edited extraction', 'danger');
    }
};

window.rejectExtraction = async function() {
    if (!currentExtractedDocId) return;

    try {
        const payload = { action: 'REJECT' };
        await window.api.post(`/api/v1/documents/${currentExtractedDocId}/extraction/action`, payload);
        window.showToast('AI extraction rejected. No records were modified.', 'info');
        closeModal('extractionConfirmModal');
        loadDocuments();
    } catch (err) {
        window.showToast(err.message || 'Failed to reject extraction', 'danger');
    }
};

/* -------------------------------------------------------------------------- */
/* Metadata & Download Utilities                                              */
/* -------------------------------------------------------------------------- */

window.viewDocumentMetadata = async function(id) {
    try {
        const res = await window.api.get(`/api/v1/documents/${id}`);
        if (res && res.data) {
            const d = res.data;
            document.getElementById('metaFileName').textContent = d.fileName;
            document.getElementById('metaCategory').textContent = d.documentCategory;
            document.getElementById('metaFy').textContent = d.financialYear;
            document.getElementById('metaSize').textContent = d.fileSizeBytes ? (d.fileSizeBytes / 1024).toFixed(1) + ' KB' : '-';
            document.getElementById('metaType').textContent = d.contentType;
            document.getElementById('metaUuid').textContent = d.uuid;
            document.getElementById('metaDate').textContent = d.uploadedAt ? new Date(d.uploadedAt).toLocaleString('en-IN') : '-';
            document.getElementById('metaStatus').textContent = d.verified ? 'Verified & Encrypted' : 'Pending Verification';
            
            document.getElementById('metaDownloadBtn').onclick = () => downloadDocument(d.id, d.fileName);
            openModal('viewDocMetaModal');
        }
    } catch (err) {
        window.showToast(err.message || 'Failed to fetch document metadata', 'danger');
    }
};

window.downloadDocument = async function(id, fileName) {
    const token = localStorage.getItem('taxease_token');
    try {
        const res = await fetch(`/api/v1/documents/${id}/download`, {
            headers: {
                'Authorization': `Bearer ${token}`
            }
        });

        if (!res.ok) {
            throw new Error(`Download failed: ${res.statusText}`);
        }

        const blob = await res.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = fileName || 'TaxEase_Document.pdf';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        window.URL.revokeObjectURL(url);
        window.showToast('Document downloaded successfully', 'success');
    } catch (err) {
        window.showToast(err.message || 'Failed to download document', 'danger');
    }
};

window.deleteDocument = async function(id) {
    if (!confirm('Are you sure you want to delete this document from the vault? This cannot be undone.')) return;
    try {
        await window.api.delete(`/api/v1/documents/${id}`);
        window.showToast('Document deleted from vault', 'info');
        loadDocuments();
    } catch (err) {
        window.showToast(err.message || 'Failed to delete document', 'danger');
    }
};

function openModal(id) {
    const m = document.getElementById(id);
    if (m) m.classList.add('show');
}

function closeModal(id) {
    const m = document.getElementById(id);
    if (m) m.classList.remove('show');
}

function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}
