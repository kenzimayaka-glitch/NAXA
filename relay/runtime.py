"""Composition for an existing private serialized application worker, no public admin routes."""
from dataclasses import dataclass
import re
import time
from broker import Broker, Scope, HttpV1, SENDER, PRODUCTS, HANDLE, require, tag, workload, routes
from gateway import Authority, Ingress, committed


@dataclass(frozen=True)
class Permit:
    # Issued by the private deployment authority, never read from a client request.
    scope: Scope
    synthetic: bool
    until: int


def bind(directory, database, provider, projected_file, permit=None, clock=time.time):
    pins=[directory.target(app) for app in sorted(PRODUCTS)]
    registry=routes(pins)
    authority=Authority(directory,clock)
    for p in pins:
        require(directory.project_verified(p,SENDER) is True)
    require(directory.workload_verified(provider,SENDER) is True)
    credentials=workload(provider,projected_file)
    pilot=None
    if permit is not None:
        require(isinstance(permit,Permit) and permit.synthetic is True and permit.scope.app=="my-naxa"
                and HANDLE.fullmatch(permit.scope.installation)
                and clock()<permit.until<=authority.lease(permit.scope).until
                and directory.pilot_verified(permit) is True)
        pilot=tag(permit.scope.__dict__)
    def authorized():
        require(permit is not None and clock()<permit.until and directory.pilot_verified(permit) is True
                and directory.workload_verified(provider,SENDER) is True
                and directory.project_verified(registry["my-naxa"],SENDER) is True)
        token=credentials()
        require(clock()<permit.until and directory.pilot_verified(permit) is True)
        return token
    transport=HttpV1(pins,authorized,pilot)
    broker=Broker(database,authority,pins,transport,clock)
    return broker, {app:Ingress(broker,app) for app in registry}
