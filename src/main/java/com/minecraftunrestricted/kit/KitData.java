package com.minecraftunrestricted.kit;

import com.google.gson.JsonElement;

import java.util.ArrayList;
import java.util.List;

/** A saved kit: a name plus the items, each stored as the JSON form of an item stack. */
public class KitData {
    public String name = "Kit";
    public List<JsonElement> items = new ArrayList<>();
}
