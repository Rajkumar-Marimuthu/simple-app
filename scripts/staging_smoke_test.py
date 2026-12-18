#!/usr/bin/env python3
"""Verify the deployed staging API without printing credentials or CSRF tokens."""

import base64
import http.client
import json
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid
from http.cookiejar import CookieJar


class SmokeTestError(Exception):
    """A safe-to-report integration check failure."""


class RejectRedirectHandler(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, request, response, code, message, headers, new_url):
        return None


def fail(message):
    raise SmokeTestError(message)


def load_config():
    base_url = os.environ.get("STAGING_BASE_URL", "").rstrip("/")
    username = os.environ.get("STAGING_USERNAME", "")
    password = os.environ.get("STAGING_PASSWORD", "")
    try:
        parsed_url = urllib.parse.urlsplit(base_url)
        parsed_url.port
    except ValueError:
        fail("STAGING_BASE_URL is invalid.")

    if parsed_url.scheme != "https" or not parsed_url.hostname:
        fail("STAGING_BASE_URL must be an HTTPS origin.")
    if parsed_url.username or parsed_url.password or parsed_url.path not in ("", "/"):
        fail("STAGING_BASE_URL must not contain credentials or a path.")
    if parsed_url.query or parsed_url.fragment:
        fail("STAGING_BASE_URL must not contain a query or fragment.")
    if not username or not password:
        fail("Staging credentials are missing.")
    return base_url, username, password


def request(opener, url, method, authorization, body=None, headers=None):
    request_headers = {
        "Accept": "application/json",
        "Authorization": authorization,
    }
    if headers:
        request_headers.update(headers)
    if body is not None:
        request_headers["Content-Type"] = "application/json"

    http_request = urllib.request.Request(
        url,
        data=body,
        headers=request_headers,
        method=method,
    )
    try:
        with opener.open(http_request, timeout=20) as response:
            return response.status, response.headers, response.read()
    except urllib.error.HTTPError as error:
        error.close()
        return error.code, error.headers, b""
    except (
        urllib.error.URLError,
        http.client.HTTPException,
        TimeoutError,
        OSError,
    ) as error:
        fail(f"{method} request failed ({type(error).__name__}).")


def decode_json(body, operation):
    try:
        return json.loads(body)
    except (json.JSONDecodeError, UnicodeDecodeError):
        fail(f"{operation} returned invalid JSON.")


def expect_status(status, expected, operation):
    if status != expected:
        fail(f"{operation} returned HTTP {status}; expected HTTP {expected}.")


def run_smoke_test(base_url, username, password):
    credentials = f"{username}:{password}".encode("utf-8")
    authorization = "Basic " + base64.b64encode(credentials).decode("ascii")
    cookies = CookieJar()
    opener = urllib.request.build_opener(
        urllib.request.HTTPCookieProcessor(cookies),
        RejectRedirectHandler(),
    )

    health_status, _, health_body = request(
        opener, f"{base_url}/actuator/health", "GET", authorization
    )
    expect_status(health_status, 200, "Health check")
    health = decode_json(health_body, "Health check")
    if not isinstance(health, dict) or health.get("status") != "UP":
        fail("Health check did not report UP.")
    print("Health check passed.")

    csrf_status, csrf_headers, csrf_body = request(
        opener, f"{base_url}/csrf", "GET", authorization
    )
    expect_status(csrf_status, 200, "CSRF token request")
    if "no-store" not in csrf_headers.get("Cache-Control", "").lower():
        fail("CSRF response is missing Cache-Control: no-store.")
    token_response = decode_json(csrf_body, "CSRF token request")
    if not isinstance(token_response, dict):
        fail("CSRF token request returned an invalid response.")
    csrf_header = token_response.get("headerName")
    csrf_token = token_response.get("token")
    if not isinstance(csrf_header, str) or not re.fullmatch(
        r"[!#$%&'*+.^_`|~0-9A-Za-z-]+", csrf_header
    ):
        fail("CSRF response has an invalid header name.")
    if not isinstance(csrf_token, str) or not csrf_token:
        fail("CSRF response has no token.")
    if any(ord(character) < 32 or ord(character) > 126 for character in csrf_token):
        fail("CSRF response has an invalid token.")
    if not list(cookies):
        fail("CSRF request did not establish a session cookie.")

    customer_email = f"ci-smoke-{uuid.uuid4()}@example.test"
    customer_body = json.dumps(
        {"name": "CI staging smoke test", "email": customer_email}
    ).encode("utf-8")
    create_status, create_headers, create_body = request(
        opener,
        f"{base_url}/api/v1/customers",
        "POST",
        authorization,
        body=customer_body,
        headers={csrf_header: csrf_token},
    )
    expect_status(create_status, 201, "Customer creation")
    location_header = create_headers.get("Location")
    if not location_header:
        fail("Customer creation response is missing Location.")
    created = decode_json(create_body, "Customer creation")
    if not isinstance(created, dict):
        fail("Customer creation returned an invalid response.")
    customer_id = created.get("id")
    if not isinstance(customer_id, str):
        fail("Customer creation response has no customer ID.")
    try:
        customer_id = str(uuid.UUID(customer_id))
    except ValueError:
        fail("Customer creation response has an invalid customer ID.")
    if created.get("email") != customer_email:
        fail("Customer creation response did not preserve the submitted email.")

    expected_path = f"/api/v1/customers/{customer_id}"
    try:
        location_path = urllib.parse.urlsplit(location_header).path
    except ValueError:
        fail("Customer creation returned an invalid Location.")
    if location_path != expected_path:
        fail("Customer creation returned an unexpected Location.")

    get_status, _, get_body = request(
        opener,
        f"{base_url}{expected_path}",
        "GET",
        authorization,
    )
    expect_status(get_status, 200, "Customer retrieval")
    retrieved = decode_json(get_body, "Customer retrieval")
    if not isinstance(retrieved, dict):
        fail("Customer retrieval returned an invalid response.")
    if retrieved.get("id") != customer_id or retrieved.get("email") != customer_email:
        fail("Retrieved customer does not match the created customer.")
    print("CSRF session flow and customer create/retrieve checks passed.")


def main():
    try:
        run_smoke_test(*load_config())
    except SmokeTestError as error:
        print(f"Staging integration check failed: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
