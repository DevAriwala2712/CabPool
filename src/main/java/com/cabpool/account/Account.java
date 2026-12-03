package com.cabpool.account;
/** Public account data. Password hashes never leave the authentication service. */
public record Account(long id, String name, String email) { }
