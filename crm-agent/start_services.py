"""Start Agent + an isolated product MCP instance, leaving WorkBuddy's port untouched."""
import json
import os
import shutil
import socket
import subprocess
import time
from urllib.request import urlopen
from pathlib import Path
from agent import load_env, ROOT
from sync_config import sync_config


def main():
    sync_config()
    load_env(ROOT / '.env')
    key = os.getenv('AGENT_INTERNAL_KEY', '')
    mcp_key = os.getenv('PRODUCT_MCP_AGENT_KEY', '')
    if min(len(key), len(mcp_key)) < 32:
        raise SystemExit('Configure internal keys in crm-agent/.env first.')
    for port in (8091, 3101, 3102, 3103, 3104, 3105, 3106):
        with socket.socket() as check:
            if check.connect_ex(('127.0.0.1', port)) == 0:
                raise SystemExit(f'Port {port} already in use; no service was stopped or started.')
    node = shutil.which('node') or r'C:\Program Files\nodejs\node.exe'
    mcp = ROOT.parent / 'product-mcp'
    if not (mcp / 'dist/index.js').exists():
        raise SystemExit('Run npm run build in product-mcp first.')
    customer = ROOT.parent / 'customer-mcp'
    if not (customer / 'dist/index.js').exists() or len(os.getenv('CUSTOMER_MCP_KEY', '')) < 32:
        raise SystemExit('Build customer-mcp and configure CUSTOMER_MCP_KEY first.')
    quotation = ROOT.parent / 'quotation-mcp'
    if not (quotation / 'dist/index.js').exists() or len(os.getenv('QUOTATION_MCP_KEY', '')) < 32:
        raise SystemExit('Build quotation-mcp and configure QUOTATION_MCP_KEY first.')
    order = ROOT.parent / 'order-mcp'
    if not (order / 'dist/index.js').exists() or len(os.getenv('ORDER_MCP_KEY', '')) < 32:
        raise SystemExit('Build order-mcp and configure ORDER_MCP_KEY first.')
    after_sales = ROOT.parent / 'after-sales-mcp'
    if not (after_sales / 'dist/index.js').exists() or len(os.getenv('AFTER_SALES_MCP_KEY', '')) < 32:
        raise SystemExit('Build after-sales-mcp and configure AFTER_SALES_MCP_KEY first.')
    account = ROOT.parent / 'account-mcp'
    if not (account / 'dist/index.js').exists() or len(os.getenv('ACCOUNT_MCP_KEY', '')) < 32:
        raise SystemExit('Build account-mcp and configure ACCOUNT_MCP_KEY first.')
    flags = subprocess.CREATE_NO_WINDOW if os.name == 'nt' else 0
    env = {**os.environ, 'MCP_PORT': '3101', 'MCP_AGENT_KEY': mcp_key}
    handles = []
    processes = []
    children = []
    try:
        for name, cmd, cwd, child_env in (
            ('product-mcp', [node, '--env-file-if-exists=.env', 'dist/index.js'], mcp, env),
            ('customer-mcp', [node, str(customer / 'dist/index.js')], customer, {**os.environ, 'CUSTOMER_MCP_PORT': '3102'}),
            ('quotation-mcp', [node, str(quotation / 'dist/index.js')], quotation, {**os.environ, 'QUOTATION_MCP_PORT': '3103'}),
            ('order-mcp', [node, str(order / 'dist/index.js')], order, {**os.environ, 'ORDER_MCP_PORT': '3104'}),
            ('after-sales-mcp', [node, str(after_sales / 'dist/index.js')], after_sales, {**os.environ, 'AFTER_SALES_MCP_PORT': '3105'}),
            ('account-mcp', [node, str(account / 'dist/index.js')], account, {**os.environ, 'ACCOUNT_MCP_PORT': '3106'}),
            ('agent', [shutil.which('python') or 'python', str(ROOT / 'agent.py')], ROOT, os.environ.copy())
        ):
            out = open(ROOT / (name + '.stdout.log'), 'ab')
            err = open(ROOT / (name + '.stderr.log'), 'ab')
            handles.extend([out, err])
            process = subprocess.Popen(cmd, cwd=cwd, env=child_env, stdout=out, stderr=err,
                                       creationflags=flags)
            children.append(process)
            processes.append({'name': name, 'pid': process.pid})
        ports = [3101,3102,3103,3104,3105,3106,8091]
        for process, port in zip(children, ports):
            deadline = time.monotonic() + 15
            while True:
                if process.poll() is not None:
                    raise RuntimeError(f'Service on port {port} exited; inspect local stderr log.')
                try:
                    with urlopen(f'http://127.0.0.1:{port}/health', timeout=1) as response:
                        if json.load(response).get('status') == 'ok':
                            break
                except (OSError, ValueError):
                    pass
                if time.monotonic() >= deadline:
                    raise RuntimeError(f'Service health check timed out on port {port}.')
                time.sleep(0.15)
        temporary = ROOT / '.runtime.json.tmp'
        temporary.write_text(json.dumps(processes), encoding='utf-8')
        temporary.replace(ROOT / '.runtime.json')
        print('Started local services; PID records: crm-agent/.runtime.json')
        print('Agent: http://127.0.0.1:8091/health')
        print('Product MCP: http://127.0.0.1:3101/health')
        print('Customer MCP: http://127.0.0.1:3102/health')
        print('Quotation MCP: http://127.0.0.1:3103/health')
        print('Order MCP: http://127.0.0.1:3104/health')
        print('After-sales MCP: http://127.0.0.1:3105/health')
        print('Account MCP: http://127.0.0.1:3106/health')
    except BaseException:
        for child in children:
            if child.poll() is None:
                child.terminate()
                try:
                    child.wait(timeout=4)
                except subprocess.TimeoutExpired:
                    child.kill()
                    child.wait(timeout=4)
        raise
    finally:
        for handle in handles:
            handle.close()


if __name__ == '__main__':
    main()
