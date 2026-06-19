function base64UrlToBuffer(value) {
    const padding = '='.repeat((4 - value.length % 4) % 4);
    const base64 = (value + padding).replace(/-/g, '+').replace(/_/g, '/');
    const raw = window.atob(base64);
    const buffer = new Uint8Array(raw.length);
    for (let i = 0; i < raw.length; i++) {
        buffer[i] = raw.charCodeAt(i);
    }
    return buffer;
}

function bufferToBase64Url(buffer) {
    const bytes = new Uint8Array(buffer);
    let binary = '';
    bytes.forEach(byte => binary += String.fromCharCode(byte));
    return window.btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function credentialIdToBuffer(id) {
    if (typeof id === 'string') {
        return base64UrlToBuffer(id);
    }
    if (Array.isArray(id)) {
        return new Uint8Array(id);
    }
    return id;
}

function prepareCreationOptions(options) {
    options.challenge = base64UrlToBuffer(options.challenge);
    if (options.user && options.user.id) {
        options.user.id = credentialIdToBuffer(options.user.id);
    }
    if (options.excludeCredentials) {
        options.excludeCredentials = options.excludeCredentials.map(item => ({
            ...item,
            id: credentialIdToBuffer(item.id)
        }));
    }
    return options;
}

function prepareRequestOptions(options) {
    options.challenge = base64UrlToBuffer(options.challenge);
    options.allowCredentials = (options.allowCredentials || []).map(item => ({
        ...item,
        id: credentialIdToBuffer(item.id)
    }));
    return options;
}

function serializePublicKeyCredential(credential) {
    if (typeof credential.toJSON === 'function') {
        return credential.toJSON();
    }

    const response = credential.response;
    const serialized = {
        id: credential.id,
        rawId: bufferToBase64Url(credential.rawId),
        type: credential.type,
        response: {
            clientDataJSON: bufferToBase64Url(response.clientDataJSON)
        },
        clientExtensionResults: credential.getClientExtensionResults
            ? credential.getClientExtensionResults()
            : {}
    };

    if (response.attestationObject) {
        serialized.response.attestationObject = bufferToBase64Url(response.attestationObject);
    }
    if (response.authenticatorData) {
        serialized.response.authenticatorData = bufferToBase64Url(response.authenticatorData);
    }
    if (response.signature) {
        serialized.response.signature = bufferToBase64Url(response.signature);
    }
    if (response.userHandle) {
        serialized.response.userHandle = bufferToBase64Url(response.userHandle);
    }

    return serialized;
}

async function readApiError(response, fallbackMessage) {
    try {
        const payload = await response.json();
        if (payload && payload.error_description) {
            return payload.error_description;
        }
    } catch (error) {
        // Ignore non-JSON error bodies.
    }
    return fallbackMessage;
}
