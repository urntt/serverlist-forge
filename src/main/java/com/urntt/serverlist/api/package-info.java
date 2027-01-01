/**
 * The public API of serverlist. Everything in this package follows the mod's Semantic Versioning: breaking changes only
 * happen in a new major version. Classes outside this package are internal and may change at any time.
 *
 * <p>The API lets other mods add buttons to the Add Server and Edit Server screens ({@code GuiScreenAddServer}) without
 * positioning them by hand. Implement {@link com.urntt.serverlist.api.ServerInfoScreenExtension} and announce the class
 * to serverlist with {@code FMLInterModComms}. Forge drops the message if serverlist is not installed, and nothing else
 * loads the class, so a mod can use the API as an optional dependency.
 */
package com.urntt.serverlist.api;
