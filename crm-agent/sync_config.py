"""Generate ignored Java connection configuration; never print credentials."""
import os
from urllib.parse import urlparse
from agent import ROOT, load_env


def sync_config():
    load_env(ROOT / '.env')
    key = os.getenv('AGENT_INTERNAL_KEY', '')
    if len(key) < 32 or not key.isascii() or not all(c.isalnum() or c in '-_' for c in key):
        raise SystemExit('AGENT_INTERNAL_KEY must contain at least 32 ASCII letters/digits/-/_.')
    url = os.getenv('CRM_AGENT_URL', 'http://127.0.0.1:' + os.getenv('AGENT_PORT', '8091'))
    parsed = urlparse(url)
    if parsed.scheme != 'http' or parsed.hostname not in ('127.0.0.1', 'localhost') or parsed.username or parsed.password or parsed.query or parsed.fragment:
        raise SystemExit('CRM_AGENT_URL must be a local HTTP service address.')
    target = ROOT.parent / 'backend' / 'assistant-local.properties'
    target.write_text('# Generated locally. Do not commit.\n'
                      'crm.agent.url=${CRM_AGENT_URL:' + url + '}\n'
                      'crm.agent.key=${CRM_AGENT_KEY:' + key + '}\n', encoding='ascii')
    return target


if __name__ == '__main__':
    sync_config()
    print('Local Java-Agent connection configuration synchronized; restart Java backend to load it.')
